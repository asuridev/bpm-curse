# Lab 5 — Pagos con fallos, reintentos y timeouts

**Módulo:** 5 · **Duración estimada:** 3-4 h · **Código Java:** sí

## Objetivo

Experimentar en carne propia los tres tipos de fallo: error de negocio con ruta alternativa (`bpmnError` + boundary), fallo técnico transitorio con retries/backoff, y fallo permanente con incident + rescate en Operate.

## Escenario

Proceso de **cobro de pedido** contra un PSP simulado que se comporta según el número de tarjeta:

| Tarjeta termina en | Comportamiento del PSP simulado |
|---|---|
| `0` | Rechazo de negocio: "fondos insuficientes" |
| `5` | Falla técnica transitoria: falla los 2 primeros intentos, funciona al 3.º |
| `9` | Falla técnica permanente: siempre 500 |
| otro | Pago exitoso |

Proceso:

```
inicio → [Capturar pago ⚙ pagos.capturar (retries=4)]
   │        └─ ⚡ error PAGO_RECHAZADO → [Notificar rechazo ⚙ pagos.notificar-rechazo] → fin: Rechazado
   └─ ok → [Emitir recibo ⚙ pagos.recibo (+ timer boundary no interrumpiente PT1M → recordatorio)] → fin: Cobrado
```

## Parte A — Explorar el starter

1. Abre el BPMN: localiza el **error boundary event** (error code `PAGO_RECHAZADO`) y el campo *Retries* = `4` de la task "Capturar pago".
2. Revisa `PspSimulado.java`: implementa la tabla de comportamientos de arriba (cuenta intentos por pedido en memoria).
3. Arranca la app con c8run arriba.

✅ **Checkpoint A:** proceso `cobro-pedido` desplegado.

## Parte B — Error de negocio

Completa el TODO en `PagoWorkers.capturar(...)`: si el PSP devuelve `RECHAZADO`, lanza `CamundaError.bpmnError("PAGO_RECHAZADO", motivo, Map.of("motivoRechazo", motivo))`.

Ejecuta:

```bash
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "cobro-pedido", "variables": {"pedidoId": "P-10", "tarjeta": "4111111111110", "total": 100}}'
```

✅ **Checkpoint B:** la instancia sale por el boundary event → corre `pagos.notificar-rechazo` → fin `Rechazado`. En Operate NO hay incident y la variable `motivoRechazo` existe. Observa que los retries no se consumieron.

## Parte C — Fallo transitorio con backoff

Completa el TODO de reintentos: cuando el PSP lance `PspTransitorioException`, lanza

```java
throw CamundaError.jobError("PSP no disponible", Map.of(),
        job.getRetries() - 1, Duration.ofSeconds(5));
```

Ejecuta con tarjeta terminada en `5` y cronometra los logs.

✅ **Checkpoint C:** ves 2 fallos separados ~5 s y al 3.er intento el pago sale; la instancia termina en `Cobrado` **sin intervención humana**. Explica: ¿cuántos retries quedaban al final?

## Parte D — Incident y rescate

1. Ejecuta con tarjeta terminada en `9` (`pedidoId: "P-30"`). Tras 4 intentos → **incident**.
2. En Operate abre el incident: lee el mensaje y el stacktrace.
3. Rescate: edita la variable `tarjeta` de la instancia a una terminada en `1` y pulsa **Retry**.

✅ **Checkpoint D:** la instancia rescatada completa en `Cobrado`. Reflexiona: en tus microservicios actuales, ¿qué pasaría con ese cobro fallido?

## Parte E — Recordatorio no interrumpiente

La task "Emitir recibo" tiene un timer boundary **no interrumpiente** de 1 min que dispara `pagos.recordatorio`. Para verlo: comenta temporalmente la anotación `@JobWorker` del worker `pagos.recibo` (así el job queda pendiente), ejecuta un pago exitoso y espera 1 min.

✅ **Checkpoint E:** el recordatorio corre MIENTRAS "Emitir recibo" sigue pendiente. Restaura el worker; el job pendiente se completa solo (el lock ya expiró y el worker lo retoma).

## Ejercicio de diseño final

En papel (o en el Modeler): agrega "reintentar con otro medio de pago": tras `PAGO_RECHAZADO`, una user task "Elegir otro medio" con timer de 2 días; si elige → vuelve a capturar; si no → fin `Rechazado`. Dibuja el ciclo. ¿Qué problema podría causar un bucle infinito y cómo lo limitarías? (pista: contador como variable + gateway).

## Archivos

- [`starter/`](starter/) — TODOs en `PagoWorkers.java`
- [`solucion/`](solucion/) — referencia completa

→ Siguiente: [Módulo 6 — Orquestación de microservicios](../../guias/modulo-06-orquestacion-microservicios.md)
