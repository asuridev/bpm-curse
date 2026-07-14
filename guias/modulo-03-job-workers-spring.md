# Módulo 3 — Primer Job Worker con Spring Boot

## Objetivos de aprendizaje

1. Explicar el ciclo de vida de un **job** (activate → complete/fail) y el modelo *pull*.
2. Crear un proyecto Spring Boot con `camunda-spring-boot-starter` conectado a Camunda 8 Run.
3. Implementar workers con `@JobWorker`, leer variables (`@Variable`, `@VariablesAsType`) y publicar resultados.
4. Desplegar BPMN automáticamente con `@Deployment`.

Cheatsheet de referencia: [Spring SDK](../recursos/cheatsheets/spring-sdk.md)

## 1. Cómo funciona un job worker por dentro

```mermaid
sequenceDiagram
  participant Z as Zeebe
  participant W as Worker (tu Spring Boot)
  Note over Z: token llega a service task<br/>type = "enviar-email"
  Z->>Z: crea job (estado: activatable)
  W->>Z: ActivateJobs("enviar-email", maxJobs, timeout)
  Z-->>W: job + variables (lock por 'timeout')
  W->>W: ejecuta TU lógica
  alt éxito
    W->>Z: CompleteJob(+ variables de salida)
    Note over Z: token avanza
  else fallo
    W->>Z: FailJob(retries - 1, mensaje)
    Note over Z: si retries > 0 → otro intento<br/>si retries = 0 → INCIDENT
  end
```

Puntos que debes interiorizar:

- **Pull, no push**: Zeebe nunca llama a tu servicio. Tu worker pide trabajo (long polling o *job streaming*). Por eso no necesitas exponer endpoints para el motor ni abrir puertos de entrada.
- **Lock con timeout**: al activar un job, queda bloqueado un tiempo (default 5 min). Si tu worker muere sin completar, el job se vuelve a repartir. **De aquí nace el requisito de idempotencia**: tu lógica puede ejecutarse dos veces para el mismo job.
- **Retries**: cada service task tiene `retries` (default 3). Una excepción no controlada en tu worker consume un retry. Con 0 retries → incident en Operate, donde un operador puede corregir y reintentar.
- El starter de Spring maneja todo el plumbing (threads, polling/streaming, (de)serialización JSON); tú escribes un método.

## 2. Anatomía del proyecto

```
src/main/java/...
├── App.java                  // @SpringBootApplication + @Deployment
├── worker/RegistroWorkers.java   // métodos @JobWorker
└── model/Usuario.java        // record para variables tipadas
src/main/resources/
├── application.yaml           // camunda.client.*
└── bpmn/registro-usuario.bpmn
```

```yaml
# application.yaml — conexión a c8run local
camunda:
  client:
    mode: self-managed
    grpc-address: http://localhost:26500
    rest-address: http://localhost:8080
```

```java
@SpringBootApplication
@Deployment(resources = "classpath*:/bpmn/**/*.bpmn")  // despliega al arrancar (idempotente: versiona solo si cambió)
public class App { ... }
```

## 3. Las tres formas de leer variables

```java
// 1. Una a una, tipadas — la más común
@JobWorker(type = "validar-datos")
public void validar(@Variable String email, @Variable("edad") Integer edadUsuario) { ... }

// 2. Objeto completo (record/POJO) — cuando son varias
@JobWorker(type = "crear-cuenta")
public Map<String, Object> crear(@VariablesAsType Usuario usuario) {
    String id = servicio.crear(usuario);
    return Map.of("usuarioId", id);      // ← variables de SALIDA al proceso
}

// 3. Job crudo — acceso total (headers, retries, key)
@JobWorker(type = "enviar-email")
public void enviar(ActivatedJob job) {
    var vars = job.getVariablesAsMap();
    log.info("job {} intento {}", job.getKey(), job.getRetries());
}
```

Reglas del retorno:

- `void` → completa sin variables nuevas.
- `Map<String,Object>` u objeto → sus campos se convierten en variables del proceso.
- Con `autoComplete = false` tomas control manual (`JobClient.newCompleteCommand`), útil para completar asíncronamente.

## 4. Analogía Spring que lo hace clic

`@JobWorker` es a Zeebe lo que `@KafkaListener` es a Kafka: un método suscrito a una fuente de trabajo, con deserialización automática y un contenedor que maneja threads y reintentos. Diferencias clave: el "topic" es el *job type*, el ack es `complete`, el nack es `fail` con retries gestionados por el motor, y hay lock con timeout en lugar de offsets.

## 5. Errores típicos y su diagnóstico

| Síntoma | Causa probable |
|---|---|
| El proceso se queda en la service task y ningún log en tu app | `type` del BPMN ≠ `type` del `@JobWorker` (revisa mayúsculas/guiones) |
| `io.grpc...UNAVAILABLE` al arrancar | c8run no está corriendo o el puerto gRPC no es 26500 |
| Variables llegan `null` | El nombre de `@Variable` no coincide exactamente con la variable del proceso |
| Incident "Expected to deploy..." | BPMN inválido; ábrelo en el Modeler y revisa problems |
| El mismo job se procesa dos veces | Tu worker tardó más que el lock timeout → sube el `timeout` del worker o baja el trabajo por job |

## Autoevaluación

1. ¿Por qué el modelo pull permite que tu microservicio esté detrás de un firewall sin puertos abiertos hacia él?
2. Un job con `retries = 3` falla 3 veces. ¿Qué ve el operador y dónde? ¿Qué puede hacer?
3. ¿Qué diferencia práctica hay entre devolver un `Map` y usar `autoComplete = false`?
4. Tu worker tarda 10 min en procesar y el lock es de 5. ¿Qué bug observarás y cómo lo arreglas?
5. ¿Qué hace exactamente `@Deployment` al arrancar la app dos veces seguidas sin cambiar el BPMN?

## Siguiente paso

→ [Lab 3: Registro de usuarios con service tasks](../labs/lab-03-primer-worker/LAB.md)
