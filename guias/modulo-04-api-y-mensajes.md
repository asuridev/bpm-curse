# Módulo 4 — Comunicación con procesos: API y mensajes

## Objetivos de aprendizaje

1. Iniciar instancias de proceso desde tu código con `CamundaClient` (y desde REST).
2. Entender la **correlación de mensajes**: cómo un evento externo encuentra a *su* instancia.
3. Usar **message catch events**, **receive tasks** y **message start events**.
4. Diseñar el "diálogo" entre microservicios y procesos: cuándo iniciar, cuándo correlacionar.

## 1. Iniciar procesos desde tu microservicio

Hasta ahora iniciaste instancias desde el Modeler/curl. En la vida real las inicia tu código, típicamente en un endpoint REST o un listener de eventos:

```java
@RestController
@RequiredArgsConstructor
class PedidoController {

    private final CamundaClient camunda;   // bean auto-configurado por el starter

    @PostMapping("/pedidos")
    ResponseEntity<?> crear(@RequestBody Pedido pedido) {
        var instancia = camunda.newCreateInstanceCommand()
            .bpmnProcessId("proceso-pedido")
            .latestVersion()
            .variables(Map.of("pedidoId", pedido.id(), "total", pedido.total()))
            .send().join();

        return ResponseEntity.accepted()
            .body(Map.of("processInstanceKey", instancia.getProcessInstanceKey()));
    }
}
```

Variantes útiles:

- `.withResult()` — espera (bloqueante) a que la instancia **termine** y devuelve sus variables. Solo para procesos cortos y síncronos (validaciones, cálculos); no lo uses con user tasks o timers de días.
- `send()` devuelve un future: en un controller WebFlux puedes encadenarlo sin `join()`.

## 2. El problema de la correlación

Escenario: el proceso del pedido 4711 está **esperando la confirmación del pago**. Tu microservicio de pagos recibe un webhook del PSP: "pago del pedido 4711 aprobado". ¿Cómo llega esa noticia exactamente a la instancia del pedido 4711 (y no a la del 4712)?

Respuesta: **mensajes con correlation key**.

```mermaid
sequenceDiagram
  participant P as Proceso pedido 4711<br/>(message catch event)
  participant Z as Zeebe
  participant MS as Microservicio pagos
  Note over P: token espera mensaje<br/>"pago-confirmado"<br/>correlationKey = pedidoId (4711)
  MS->>Z: publishMessage(name="pago-confirmado",<br/>correlationKey="4711", vars={monto: ...})
  Z->>Z: busca suscripción con<br/>nombre Y clave coincidentes
  Z->>P: entrega el mensaje → token avanza
```

Las dos mitades del contrato:

**En el BPMN** (message catch event o receive task):
- *Message name*: `pago-confirmado` (constante)
- *Subscription correlation key*: `= pedidoId` (expresión FEEL evaluada con las variables de LA instancia → "4711")

**En tu código**:

```java
camunda.newPublishMessageCommand()
    .messageName("pago-confirmado")
    .correlationKey(pedidoId)                 // el MISMO valor
    .variables(Map.of("montoPagado", monto))  // se agregan a la instancia
    .timeToLive(Duration.ofMinutes(10))       // ver buffering abajo
    .send().join();
```

### Message buffering (TTL): la carrera que te salvará

¿Y si el pago llega **antes** de que el proceso alcance el catch event? Sin más, el mensaje se perdería. El `timeToLive` hace que Zeebe **guarde** el mensaje ese tiempo; cuando la instancia llegue al catch event, correlaciona con el mensaje bufferizado. Esto elimina la clásica race condition de sistemas distribuidos. Con TTL 0, el mensaje solo correlaciona si alguien ya está esperando.

Además, Zeebe deduplica: un mensaje con el mismo `name` + `correlationKey` + `messageId` no se entrega dos veces (pasa un `messageId` idempotente si tu publicador puede reintentar).

## 3. Formas de recibir mensajes en el proceso

| Elemento | Uso |
|---|---|
| **Intermediate message catch event** | El flujo se detiene a esperar el mensaje |
| **Receive task** | Igual, pero como tarea (permite boundary events encima) |
| **Message boundary event** | Mientras una actividad corre, un mensaje puede interrumpirla o generar un flujo paralelo (p. ej. "cancelación del cliente") |
| **Message start event** | El mensaje **crea** una instancia nueva (no requiere correlation key) |
| **Event-based gateway** | Espera "lo primero que llegue": mensaje A, mensaje B o timeout |

Patrón oro para esperas con plazo: **event-based gateway** con message catch + timer → "espera la confirmación del pago 30 minutos; si no llega, cancela".

## 4. ¿API o mensaje? Guía de decisión

| Necesitas | Usa |
|---|---|
| Crear una instancia desde una acción del usuario | `newCreateInstanceCommand` |
| Crear una instancia desde un evento externo (Kafka, webhook) | Message start event + publish |
| Avisarle a una instancia concreta que algo pasó | Publish message con correlation key |
| Resultado inmediato de un proceso corto | `newCreateInstanceCommand().withResult()` |
| Que un humano decida | User task (no mensaje) |

Regla mental: **create instance = POST; message = evento dirigido**. Los microservicios publican hechos; la correlación los enruta.

## 5. Errores comunes

- **Correlation key con tipo distinto**: si la variable `pedidoId` es número y publicas `"4711"` (string), no correlaciona. Estándar: usa siempre strings.
- **Olvidar el TTL**: mensajes que llegan "temprano" se pierden con TTL 0.
- **Mensaje sin nadie esperando y sin start event**: se descarta silenciosamente al expirar el TTL — revisa nombre exacto del mensaje.
- **Usar mensajes para todo**: si simplemente el proceso debe llamar a un servicio, eso es una service task; los mensajes son para eventos que *llegan* al proceso.

## Autoevaluación

1. ¿Por qué `withResult()` sería un bug en un proceso con una user task?
2. Explica la diferencia entre `correlationKey` y `messageId`.
3. El webhook de pago puede llegar 2 segundos antes de que el proceso esté esperando. ¿Cómo lo resuelves sin tocar tu código de negocio?
4. Modela mentalmente: "esperar confirmación 30 min; si no llega, cancelar pedido". ¿Qué elementos BPMN usas?
5. ¿Cuándo usarías un message start event en lugar de `newCreateInstanceCommand`?

## Siguiente paso

→ [Lab 4: Pedidos — iniciar procesos y correlacionar pagos](../labs/lab-04-mensajes-pedidos/LAB.md)
