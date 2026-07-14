# Módulo 5 — Manejo de errores y resiliencia

## Objetivos de aprendizaje

1. Clasificar fallos: **error de negocio** vs **fallo técnico transitorio** vs **fallo técnico permanente**, y tratarlos de forma distinta.
2. Usar `CamundaError.bpmnError` + **error boundary events** para rutas de negocio alternativas.
3. Controlar reintentos: `retries`, `retryBackoff`, `CamundaError.jobError`.
4. Diseñar timeouts con timers y entender el rol del operador ante **incidents**.

## 1. La taxonomía que ordena todo

| Tipo de fallo | Ejemplo | ¿Quién lo maneja? | Herramienta |
|---|---|---|---|
| **Error de negocio** | Tarjeta rechazada, stock agotado, cliente vetado | El **proceso** (hay ruta alternativa modelada) | `bpmnError` + error boundary event |
| **Técnico transitorio** | Timeout del PSP, 503, deadlock de BD | El **motor**, reintentando | retries + backoff |
| **Técnico permanente** | Bug, dato corrupto, config mala | Un **humano** (operador/dev) | incident en Operate |

La pregunta clave ante cada `catch` que escribas en un worker: *¿negocio quiere decidir qué pasa aquí?* Si sí → `bpmnError` y dibújalo. Si no → deja que los retries hagan su trabajo y que el incident escale a un humano.

```mermaid
flowchart TD
  F[Fallo en el worker] --> Q1{¿Es un resultado<br/>de negocio esperable?}
  Q1 -- sí --> BE[throw bpmnError<br/>ruta alternativa en el BPMN]
  Q1 -- no --> Q2{¿Reintentar<br/>puede arreglarlo?}
  Q2 -- sí --> RT[dejar fallar / jobError<br/>retries con backoff]
  Q2 -- no --> IN[retries = 0 → incident<br/>interviene un operador]
```

## 2. Errores de negocio: `bpmnError` + boundary event

En el worker:

```java
import io.camunda.spring.client.exception.CamundaError;

@JobWorker(type = "pagos.capturar")
public Map<String, Object> capturar(@Variable String pedidoId, @Variable Double total) {
    var resultado = psp.capturar(pedidoId, total);
    if (resultado.rechazado()) {
        // NO es una excepción "rota": es un resultado de negocio con nombre y código
        throw CamundaError.bpmnError("PAGO_RECHAZADO", resultado.motivo(),
                Map.of("motivoRechazo", resultado.motivo()));
    }
    return Map.of("transaccionId", resultado.id());
}
```

En el BPMN: un **error boundary event** sobre la service task con *Error code* = `PAGO_RECHAZADO` → flecha hacia la ruta alternativa ("Solicitar otro medio de pago", "Notificar rechazo", etc.).

Reglas:

- Si nadie captura el error (ni boundary, ni event subprocess, subiendo por los scopes) → **incident**. Todo `bpmnError` que lances debe tener su catch dibujado.
- Los `bpmnError` **no consumen retries**: son definitivos por definición (reintentar una tarjeta vetada no la des-veta).
- El tercer parámetro (variables) viaja a la instancia: úsalo para que la ruta alternativa sepa el porqué.

## 3. Fallos técnicos: retries y backoff

Cada job nace con `retries` (configurable por task en el Modeler, default 3). Opciones en el worker:

```java
// Opción 1 — no hacer nada: cualquier excepción no controlada
// hace fail con retries-1 y el backoff por defecto del starter.

// Opción 2 — control fino con jobError:
throw CamundaError.jobError(
    "PSP timeout",              // mensaje visible en Operate
    Map.of(),                   // variables a actualizar (opcional)
    job.getRetries() - 1,       // retries restantes
    Duration.ofSeconds(30));    // retryBackoff: espera antes del siguiente intento
```

Patrón recomendado para llamadas a servicios externos: dejar la excepción salir (simple) y configurar en el BPMN `retries = 5`; si necesitas backoff exponencial, calcula el `Duration` en función de `job.getRetries()` (p. ej. `2^(maxRetries - retries)` segundos).

**Anti-patrón**: capturar todo y completar el job "para que no falle". Eso convierte fallos en datos corruptos silenciosos. El sistema de retries/incidents ES tu manejo de errores; úsalo.

## 4. Incidents: el fallo se vuelve visible y gestionable

Cuando `retries` llega a 0 (o falla una expresión FEEL, o un mapeo), Zeebe crea un **incident**: la instancia se congela en ese punto (el resto de ramas paralelas siguen) y aparece en Operate con stacktrace/mensaje.

El operador puede: corregir variables y **Retry**, o **cancelar** la instancia. Tras un despliegue con el bug corregido en el worker, el Retry usa el código nuevo (el BPMN no cambió; tu worker sí).

Esto es un cambio cultural importante: en un microservicio "suelto", un fallo así termina en un log que nadie lee y un registro huérfano en la BD. Con el motor, **ningún fallo se pierde**: queda una instancia detenida, visible, esperando reparación.

## 5. Timeouts y escalamiento

- **Timer boundary interrumpiente** sobre una tarea: "si en 2 días no se aprueba → otra ruta" (lo hiciste en el Lab 2).
- **Timer boundary NO interrumpiente**: "al día 1, envía un recordatorio, la tarea sigue viva". Puede dispararse en ciclo (`R3/P1D` = 3 recordatorios diarios).
- **Event-based gateway + timer**: para esperas de mensajes con plazo (Lab 4).
- Para "todo el proceso no debe durar más de X": timer boundary sobre un subproceso que envuelva las actividades.

## 6. Resiliencia del lado del worker (repaso ampliado)

- **Idempotencia** (Lab 3): el at-least-once delivery es una garantía, no un bug. Claves naturales, upserts, `messageId`.
- **Timeout del lock**: dimensiona `timeout` del `@JobWorker` > peor caso real de tu lógica.
- **No tragues `InterruptedException` ni bloquees indefinidamente**: el thread pool del worker es compartido.
- **Circuit breaker** (Resilience4j) *dentro* del worker está bien para proteger al servicio externo, pero el "reintento con espera" ya te lo da el motor: no dupliques capas de retry (retry del cliente HTTP × retry del motor = tormenta).

## Autoevaluación

1. El PSP responde `403 tarjeta bloqueada` y también a veces `503`. ¿Cómo tratas cada uno?
2. ¿Por qué un `bpmnError` sin boundary event que lo capture termina en incident?
3. ¿Qué pasa con las otras ramas paralelas de una instancia cuando una rama tiene un incident?
4. Diseña los reintentos para una llamada a un servicio que se cae ~1 min cada hora: ¿retries y backoff?
5. ¿Por qué "capturar todo y completar el job igual" es peor que dejar que falle?

## Siguiente paso

→ [Lab 5: Pagos con fallos, reintentos y timeouts](../labs/lab-05-errores-pagos/LAB.md)
