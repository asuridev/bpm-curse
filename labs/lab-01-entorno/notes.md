# Notes — Lab 1 (Entorno y primer proceso)

Aclaraciones y conclusiones propias de este laboratorio.

## Parte E — Activación de procesos por API REST

**Pregunta:** ¿Cada proceso modelado tiene un endpoint de entrada propio, y el cuerpo siempre lleva `processDefinitionId` + `variables`?

**Conclusión:**

> Todo proceso con **start event de tipo "none"** (inicio simple) puede activarse mediante el endpoint **único** `POST /v2/process-instances`. El cuerpo identifica el proceso con `processDefinitionId` (o `processDefinitionKey`) y, **opcionalmente**, incluye `variables`. **No hay un endpoint por proceso**: la URL es siempre la misma y es el body lo que selecciona el proceso y su modo de arranque.

### Matices importantes

1. **Un solo endpoint genérico, no uno por proceso.**
   No existe `/primer-proceso/start`. Existe un único `POST /v2/process-instances` que sirve para *cualquier* proceso desplegado. Lo que cambia es el **body**, no la URL.

   ```
   POST /v2/process-instances        ← siempre el mismo
     body: { "processDefinitionId": "primer-proceso",   ← esto selecciona el proceso
             "variables": { "nombre": "API" } }         ← opcional
   ```

2. **Identificar el proceso: dos opciones (una u otra).**
   - `processDefinitionId` → el *Process ID* del BPMN (`primer-proceso`). Arranca la **última versión** desplegada.
   - `processDefinitionKey` → clave numérica que apunta a **una versión concreta** ya desplegada.

3. **`variables` es opcional.** Si el proceso no necesita datos de entrada, se omite.

4. **Este endpoint solo activa procesos con "none start event".** El modo de arranque depende de cómo esté modelado el start event:

   | Tipo de start event | Cómo se activa |
   |---|---|
   | **None** (inicio simple, como `primer-proceso`) | `POST /v2/process-instances` |
   | **Message start event** | Publicando un mensaje (`messageName`) |
   | **Signal start event** | Emitiendo una señal (`signalName`) |
   | **Timer start event** | Lo dispara el motor solo, según el reloj |

5. La respuesta incluye `processInstanceKey`, que identifica la instancia creada.

> Este patrón "un solo endpoint genérico, distinto payload" es justo lo que hará el microservicio orquestador en los labs siguientes cuando arranque procesos desde Java.
