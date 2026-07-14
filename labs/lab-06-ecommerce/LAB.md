# Lab 6 — E-commerce con 3 microservicios orquestados

**Módulo:** 6 · **Duración estimada:** 4-6 h · **Código Java:** sí (multi-módulo Maven)

## Objetivo

Montar el patrón de referencia completo: un orquestador delgado que despliega el proceso y lo inicia por REST, y tres microservicios independientes (inventario, pagos, envíos) que solo conocen sus job types. Practicarás contratos, ruta de liberación de stock ante cobro fallido, y escalado horizontal de workers.

## Proceso de compra

```
inicio → [Reservar stock ⚙ inventario.reservar]
   │        └─ ⚡ SIN_STOCK → fin: Sin stock
   → [Cobrar ⚙ pagos.cobrar]
   │        └─ ⚡ PAGO_RECHAZADO → [Liberar stock ⚙ inventario.liberar] → fin: Pago rechazado
   → [Despachar ⚙ envios.despachar] → fin: Despachado
```

Contratos (documéntalos así en tu equipo siempre):

| Job type | IN | OUT | Errores BPMN |
|---|---|---|---|
| `inventario.reservar` | `pedidoId`, `sku`, `cantidad` | `reservaId` | `SIN_STOCK` |
| `inventario.liberar` | `reservaId` | — | — |
| `pagos.cobrar` | `pedidoId`, `total`, `tarjeta` | `transaccionId` | `PAGO_RECHAZADO` |
| `envios.despachar` | `pedidoId`, `reservaId` | `guiaEnvio` | — |

## Estructura (multi-módulo Maven)

```
solucion/
├── pom.xml                  # parent
├── orquestador/             # puerto 9100 — despliega BPMN, POST /compras
├── ms-inventario/           # puerto 9101 — stock en memoria (sku AAA: 5 unidades)
├── ms-pagos/                # puerto 9102 — rechaza tarjetas terminadas en 0
└── ms-envios/               # puerto 9103
```

El `starter/` trae el parent, el orquestador completo (con el BPMN) y los tres microservicios **con los workers vacíos (TODOs)**.

## Parte A — Levantar todo

```powershell
cd starter
mvn -q install          # compila el parent y los módulos
# en 4 terminales:
mvn -pl orquestador spring-boot:run
mvn -pl ms-inventario spring-boot:run
mvn -pl ms-pagos spring-boot:run
mvn -pl ms-envios spring-boot:run
```

✅ **Checkpoint A:** los 4 arrancan; `proceso-compra` visible en Operate.

## Parte B — Implementar los workers (cada uno en SU servicio)

1. `ms-inventario`: `inventario.reservar` — stock en memoria (`Map<String,Integer>`, el sku `AAA` inicia con 5). Sin stock → `bpmnError("SIN_STOCK", ...)`. Con stock → descuenta y devuelve `reservaId = "RSV-" + pedidoId` (idempotente). `inventario.liberar` — repone la cantidad de la reserva.
2. `ms-pagos`: `pagos.cobrar` — tarjeta terminada en `0` → `bpmnError("PAGO_RECHAZADO", ...)`; si no → `transaccionId`.
3. `ms-envios`: `envios.despachar` — devuelve `guiaEnvio = "GUIA-" + pedidoId`.

Prueba el camino feliz:

```bash
curl -X POST http://localhost:9100/compras \
  -H "Content-Type: application/json" \
  -d '{"pedidoId": "C-001", "sku": "AAA", "cantidad": 1, "total": 90000, "tarjeta": "4111111111111"}'
```

✅ **Checkpoint B:** instancia termina en `Despachado`; en los logs, cada paso corrió **en su microservicio**. En Operate ves `reservaId`, `transaccionId`, `guiaEnvio`.

## Parte C — Rutas de error entre servicios

1. **Sin stock:** compra con `cantidad: 99` → fin `Sin stock`, sin tocar pagos ni envíos.
2. **Cobro rechazado libera stock:** anota el stock actual de `AAA`; compra con tarjeta `...0`; verifica fin `Pago rechazado` y que `ms-inventario` logueó la liberación (stock restaurado — expón `GET /stock/AAA` si quieres verlo).

✅ **Checkpoint C:** el stock después del rechazo es igual al de antes de la compra. Esta pareja reservar/liberar es tu primera **compensación manual** — en el módulo 7 la harás con el patrón formal.

## Parte D — Resiliencia y escalado (experimentos)

1. **Servicio caído:** apaga `ms-pagos`, lanza una compra. La instancia espera en "Cobrar" (sin incident: no hay fallo, solo no hay worker). Enciende `ms-pagos` → continúa sola. Esto es desacoplamiento temporal real.
2. **Escalar workers:** agrega `Thread.sleep(3000)` en `envios.despachar`, lanza 10 compras y mide cuánto tardan en despachar todas. Levanta una **segunda instancia** de `ms-envios` (`mvn -pl ms-envios spring-boot:run` con `-Dspring-boot.run.arguments=--server.port=9203`) y repite: ~mitad de tiempo. Zeebe reparte jobs entre réplicas automáticamente.
3. **Orden de despliegue:** cambia el nombre de la variable de salida de `pagos.cobrar` y observa qué se rompe y dónde lo detectas. Revierte. (Lección: las variables son contrato.)

✅ **Checkpoint D:** puedes explicar por qué no se necesitó ni service discovery, ni colas, ni circuit breakers para lograr 1 y 2.

## Para reflexionar

1. ¿Qué pasa si `inventario.liberar` falla con incident? ¿El dinero del cliente está a salvo? ¿En qué orden diseñarías cobro/reserva si el negocio prefiere "jamás cobrar sin stock asegurado"?
2. ¿Dónde pondrías un event-based gateway con timeout en este proceso si el cobro fuera asíncrono (como en el Lab 4)?

## Archivos

- [`starter/`](starter/) — parent + orquestador completo + 3 servicios con TODOs
- [`solucion/`](solucion/) — todo implementado

→ Siguiente: [Módulo 7 — Patrones avanzados de BPMN y Saga](../../guias/modulo-07-patrones-avanzados.md)
