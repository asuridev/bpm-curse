# Cheatsheet BPMN 2.0 (subconjunto soportado por Camunda 8)

## Tareas (rectángulos redondeados)

| Símbolo | Tipo | Cuándo usarla | En Camunda 8 |
|---|---|---|---|
| ⚙ | **Service task** | Trabajo automático (llamar servicio, calcular) | Job worker con `type` o Connector |
| 👤 | **User task** | Un humano decide/aprueba/completa un formulario | Aparece en Tasklist |
| 📄 | **Script task** | Cálculo simple inline | Expresión FEEL (sin worker) |
| ▦ | **Business rule task** | Evaluar una decisión DMN | `decisionId` enlazado |
| ✉→ | **Send task** | Semánticamente "enviar mensaje" | Se implementa como job worker |
| ✉← | **Receive task** | Esperar un mensaje | Suscripción a mensaje con correlación |
| 🤙 | **Call activity** | Invocar otro proceso BPMN reutilizable | `processId` del proceso hijo |

## Gateways (rombos)

| Símbolo | Tipo | Semántica |
|---|---|---|
| ✕ | **Exclusive (XOR)** | Elige UNA salida según condiciones FEEL; usa siempre un default flow |
| ✚ | **Parallel (AND)** | Abre TODAS las ramas; el gateway de cierre espera a todas |
| ⬠ | **Inclusive (OR)** | Abre las ramas cuya condición sea verdadera; el cierre espera a las activas |
| ⬡✉ | **Event-based** | La primera señal que llegue (mensaje o timer) decide el camino |

Regla práctica: todo gateway que abre debería cerrarse con un gateway del mismo tipo.

## Eventos (círculos)

| Posición | Ejemplos | Uso |
|---|---|---|
| **Start** (línea fina) | none, message, timer, signal | Cómo nace la instancia |
| **Intermediate** (línea doble) | message catch/throw, timer | Esperar o emitir en mitad del flujo |
| **Boundary** (pegado a una actividad) | error, timer, message, escalation | Reaccionar mientras la actividad corre; interrumpiente (línea sólida) o no (punteada) |
| **End** (línea gruesa) | none, error, terminate, message | Cómo muere el token; terminate mata TODA la instancia |

## Subprocesos

- **Embedded subprocess**: agrupa actividades dentro del mismo proceso (útil como alcance de errores/compensación).
- **Event subprocess**: se dispara por un evento (error, mensaje, timer) en cualquier momento dentro de su alcance.
- **Multi-instance** (≡ vertical = paralelo secuencial ||| = paralelo): repite una actividad por cada elemento de una colección (`inputCollection` FEEL).

## Errores y compensación

- **Error boundary event**: captura un `BpmnError` lanzado por un worker → ruta de negocio alternativa.
- **Compensation**: cada actividad puede tener un handler de compensación; un throw de compensación los ejecuta en orden inverso (base del patrón Saga).

## Reglas de oro de modelado

1. Modela para que lo entienda negocio: nombres de tareas = "Verbo + objeto" ("Reservar vuelo").
2. Un proceso por objetivo de negocio; extrae subprocesos reutilizables a call activities.
3. Evita cruzar flujos; el proceso se lee de izquierda a derecha.
4. Los errores esperables de negocio van en el diagrama; los técnicos se resuelven con retries (no los dibujes).
