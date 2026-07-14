# Módulo 2 — BPMN 2.0 esencial

## Objetivos de aprendizaje

1. Leer y modelar diagramas BPMN con tareas, gateways y eventos básicos.
2. Entender el concepto de **token** para razonar sobre la ejecución.
3. Usar **variables de proceso** y expresiones **FEEL** en condiciones.
4. Modelar **user tasks** y completar tareas en Tasklist.

Apóyate en los cheatsheets: [BPMN](../recursos/cheatsheets/bpmn.md) · [FEEL](../recursos/cheatsheets/feel.md)

## 1. El modelo mental: tokens

Cuando arranca una instancia, imagina una **ficha (token)** puesta en el start event que avanza por las flechas (*sequence flows*):

- Al llegar a una **tarea**, espera a que la tarea termine.
- En un **gateway exclusivo**, elige exactamente UNA salida.
- En un **gateway paralelo**, se CLONA en varias fichas (y el gateway de cierre espera a que lleguen todas).
- Al llegar a un **end event**, la ficha muere. Cuando no quedan fichas, la instancia termina.

Con esta metáfora puedes predecir el comportamiento de cualquier diagrama. Operate literalmente te muestra dónde están los tokens de cada instancia.

## 2. Los elementos que cubren el 90% de los procesos reales

```mermaid
flowchart LR
  S((inicio)) --> T1[Registrar solicitud]
  T1 --> G1{¿monto > 1000?}
  G1 -- sí --> T2[/Aprobar gerente/]
  G1 -- no --> T3[Aprobación automática]
  T2 --> G2{¿aprobada?}
  G2 -- sí --> T4[Notificar aprobación]
  G2 -- no --> T5[Notificar rechazo]
  T3 --> T4
  T4 --> E1((fin aprobada))
  T5 --> E2((fin rechazada))
```

### Tareas

- **Service task** ⚙: trabajo automático. En Camunda 8 defines un *Task definition type* (p. ej. `notificar-cliente`) y un worker externo lo ejecuta (módulo 3). 
- **User task** 👤: la completa un humano en **Tasklist**. Puedes asignarla (`assignee`) o dejarla para un grupo (`candidateGroups`), y adjuntar un **formulario** (Camunda Forms, diseñado en el mismo Modeler).
- **Script task** 📄: cálculo inline con FEEL (lo usaste en el Lab 1). Para lógica de verdad, usa service tasks.

### Gateways

- **Exclusivo (XOR)** ✕: decisión. Cada flecha de salida lleva una **condición FEEL** (`= monto > 1000`). Marca siempre una salida como **default flow** (sin condición) para evitar incidents.
- **Paralelo (AND)** ✚: hace cosas en simultáneo. Ojo: el cierre espera TODAS las ramas.

### Eventos básicos

- **Start event none**: la instancia se crea por API o desde el Modeler.
- **End event none**: fin del camino del token.
- **Timer intermedio** ⏱: "espera 2 días" (`P2D`) o "espera hasta fecha". El motor duerme la instancia sin costo; ningún hilo tuyo se bloquea.

## 3. Variables de proceso

Las variables son el estado de la instancia: un documento JSON visible en Operate.

- Se crean al iniciar la instancia (payload), al completar tareas (salidas de workers o formularios) o con **mappings**.
- Las leen las condiciones FEEL, los formularios y tus workers.
- **Alcance**: por defecto son globales a la instancia. Los *input/output mappings* de cada tarea permiten renombrar/aislar (lo verás en módulo 6 al diseñar contratos limpios).

Buenas prácticas desde ya:

1. Nombres en camelCase y consistentes: `montoSolicitud`, `estadoAprobacion`.
2. Guarda **referencias** (IDs), no entidades completas: `clienteId: "C-99"`, no el cliente entero.
3. Piensa cada variable como parte del **contrato público** del proceso.

## 4. FEEL en condiciones (lo mínimo para este módulo)

```feel
= monto > 1000
= monto > 1000 and tipoCliente = "VIP"
= decision = "aprobar"        // igualdad con UN '='
```

Truco: si una condición puede recibir `null` (variable aún no definida), protégela: `= monto != null and monto > 1000`. Y siempre default flow en el XOR.

## 5. User tasks y formularios

Flujo típico de una aprobación humana:

1. En el Modeler, arrastras una user task y le enlazas un **form** (pestaña *Form* → *Camunda Form*): campos `aprobado` (checkbox) y `comentario` (text).
2. Configuras *Assignment*: `candidateGroups = "gerentes"` (en c8run, cualquier usuario los ve).
3. Al ejecutarse, la tarea aparece en **Tasklist**; el usuario la reclama (*claim*), llena el formulario y la completa.
4. Los valores del formulario se vuelven **variables** de la instancia → tu gateway decide con ellas.

Esto convierte a Tasklist en la "bandeja de pendientes" de tu organización, sin construir un frontend de aprobaciones desde cero. (En producción también puedes construir tu propia UI usando la API de user tasks — módulo 4/12.)

## 6. Errores comunes del principiante

| Error | Consecuencia | Prevención |
|---|---|---|
| XOR sin default flow | Incident si ninguna condición aplica | Default flow siempre |
| Abrir con paralelo y cerrar con exclusivo | El proceso continúa dos veces | Cierra con el mismo tipo de gateway |
| Diagrama tipo "espagueti" con flechas cruzadas | Nadie lo entiende | Izquierda→derecha, reorganiza |
| Modelar detalles técnicos (reintentos, logs) | Ruido para negocio | Eso va en el worker, no en el diagrama |
| Variables gigantes (PDFs en base64) | Rendimiento y costos | Guarda el documento fuera; pasa la URL/ID |

## Autoevaluación

1. Un token llega a un gateway paralelo que abre 3 ramas; una rama tarda 2 días (timer). ¿Cuándo continúa el proceso tras el gateway de cierre?
2. ¿Qué pasa si en un XOR dos condiciones son verdaderas a la vez? ¿Y si ninguna?
3. ¿Por qué `decision == "aprobar"` falla en FEEL?
4. ¿Dónde termina almacenado lo que un gerente escribe en el formulario de una user task?
5. ¿Por qué es mala idea guardar el objeto `cliente` completo como variable?

## Siguiente paso

→ [Lab 2: Proceso de aprobación con gateways y user tasks](../labs/lab-02-bpmn-aprobacion/LAB.md)
