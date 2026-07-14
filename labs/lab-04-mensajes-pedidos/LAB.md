# Lab 4 — Pedidos: iniciar procesos y correlacionar pagos

**Módulo:** 4 · **Duración estimada:** 3-4 h · **Código Java:** sí

## Objetivo

Construir un microservicio de pedidos que **inicia** instancias de proceso por REST y les **correlaciona** la confirmación de pago que llega por otro endpoint (simulando el webhook de un PSP). Practicarás el event-based gateway con timeout y el message buffering (TTL).

## Escenario

```
inicio → [Preparar pedido ⚙ pedidos.preparar] → ⬡ event-based gateway
             ├─ ✉ "pago-confirmado" (correlationKey = pedidoId) → [Despachar ⚙ pedidos.despachar] → fin: Despachado
             └─ ⏱ 5 minutos → [Cancelar reserva ⚙ pedidos.cancelar] → fin: Cancelado por falta de pago
```

API del microservicio:

- `POST /pedidos` → crea la instancia (`pedidoId`, `total`)
- `POST /pagos/webhook` → publica el mensaje `pago-confirmado` (body: `pedidoId`, `montoPagado`)

## Parte A — Arrancar el starter

1. c8run corriendo. Abre `starter/` y revisa el BPMN (`proceso-pedido.bpmn`): localiza el **event-based gateway**, el **message catch event** (mira su *Subscription correlation key*) y el **timer**.
2. `mvn spring-boot:run`

✅ **Checkpoint A:** proceso `proceso-pedido` visible en Operate; la app arranca sin errores.

## Parte B — Iniciar instancias desde REST

Completa el TODO de `PedidoController.crear(...)`: usa `CamundaClient.newCreateInstanceCommand()` con `bpmnProcessId("proceso-pedido")`, variables `pedidoId` (String) y `total`. Devuelve el `processInstanceKey`.

```bash
curl -X POST http://localhost:9000/pedidos \
  -H "Content-Type: application/json" \
  -d '{"pedidoId": "P-001", "total": 150000}'
```

✅ **Checkpoint B:** en Operate la instancia está detenida en el event-based gateway (token esperando). El worker `pedidos.preparar` logueó su ejecución.

## Parte C — Correlacionar el pago

Completa el TODO de `PedidoController.webhookPago(...)`: publica el mensaje `pago-confirmado` con `correlationKey = pedidoId`, variable `montoPagado` y **TTL de 10 minutos**.

```bash
curl -X POST http://localhost:9000/pagos/webhook \
  -H "Content-Type: application/json" \
  -d '{"pedidoId": "P-001", "montoPagado": 150000}'
```

✅ **Checkpoint C:** la instancia P-001 avanza: `pedidos.despachar` se ejecuta y termina en `Despachado`. En Operate, la variable `montoPagado` existe (la trajo el mensaje).

## Parte D — Probar las carreras y el timeout

1. **Timeout:** crea `P-002` y NO pagues. A los 5 minutos → `pedidos.cancelar` corre y termina en `Cancelado`. (Puedes bajar el timer a `PT1M` para no esperar.)
2. **Mensaje anticipado (buffering):** este es el experimento importante. Publica **primero** el pago de `P-003` (webhook) y **después** crea el pedido `P-003`. Gracias al TTL de 10 min, el mensaje espera en Zeebe y correlaciona apenas la instancia llega al gateway.
3. **Mensaje equivocado:** publica un pago para `P-999` (no existe). Observa que no pasa nada y el mensaje muere al expirar su TTL.

✅ **Checkpoint D:** las tres situaciones se comportan como se describe y puedes explicar por qué.

## Parte E — Ejercicio de diseño: cancelación del cliente

Agrega al proceso la posibilidad de que el cliente cancele **mientras se espera el pago**: en el event-based gateway agrega una tercera salida con message catch `pedido-cancelado` (misma correlation key) → end `Cancelado por cliente`. Expón `DELETE /pedidos/{id}` que publique ese mensaje. Redespliega (reinicia la app) y pruébalo.

✅ **Checkpoint E:** un `DELETE` sobre un pedido en espera termina la instancia en `Cancelado por cliente`.

## Para reflexionar

1. ¿Qué pasaría si dos webhooks idénticos llegan por reintento del PSP? Investiga `messageId` en el publish command y agrégalo.
2. El controller devuelve `processInstanceKey` al cliente HTTP. ¿Debería? ¿Qué identificador es mejor contrato público?

## Archivos

- [`starter/`](starter/) — completa los TODOs de `PedidoController.java`
- [`solucion/`](solucion/) — referencia completa (incluye Parte E y `messageId`)

→ Siguiente: [Módulo 5 — Manejo de errores y resiliencia](../../guias/modulo-05-errores-resiliencia.md)
