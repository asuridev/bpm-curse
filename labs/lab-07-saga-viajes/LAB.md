# Lab 7 — Saga de reserva de viaje con compensaciones

**Módulo:** 7 · **Duración estimada:** 4-5 h · **Código Java:** sí

## Objetivo

Implementar el patrón Saga de libro: reservar vuelo + hotel + auto en secuencia; ante fallo de cualquier paso, el motor compensa (cancela) automáticamente lo ya reservado, en orden inverso.

## Escenario

Una agencia de viajes. Cada proveedor simulado falla según el destino:

| Variable `destino` contiene | Falla |
|---|---|
| `"sinvuelo"` | `viajes.reservar-vuelo` → bpmnError `SIN_DISPONIBILIDAD` |
| `"sinhotel"` | `viajes.reservar-hotel` → ídem |
| `"sinauto"` | `viajes.reservar-auto` → ídem |
| otro | todo OK |

Job types: `viajes.reservar-vuelo` / `viajes.cancelar-vuelo`, ídem hotel y auto, y `viajes.confirmar` (envía la confirmación final).

## Parte A — Estudiar el modelo

Abre `starter/src/main/resources/bpmn/reserva-viaje.bpmn` en el Modeler y localiza:

1. Los **compensation boundary events** sobre las 3 tareas de reserva y sus flechas punteadas a los handlers ("Cancelar vuelo", etc.). Nota que los handlers están marcados *isForCompensation*.
2. El **error boundary event** `SIN_DISPONIBILIDAD` sobre el **embedded subprocess** que envuelve las 3 reservas (un solo catch para las tres — de eso hablaba la guía).
3. El **compensation throw event** en la ruta de error, antes del end `Viaje cancelado`.

✅ **Checkpoint A:** puedes responder sin ejecutar: si falla el hotel, ¿qué compensaciones corren y en qué orden?

## Parte B — Implementar los workers

Completa `ViajeWorkers.java` (starter con TODOs):

- Cada `reservar-*`: si `destino` contiene su palabra de fallo → `CamundaError.bpmnError("SIN_DISPONIBILIDAD", ...)`. Si no → registra la reserva en el `RegistroReservas` (en memoria) y devuelve `reservaVueloId` / `reservaHotelId` / `reservaAutoId` = `"VUE-"/"HOT-"/"AUT-" + viajeId`.
- Cada `cancelar-*`: recibe su `@Variable reserva*Id`, lo elimina del registro (idempotente) y loguea bien visible: `⟲ COMPENSANDO: cancelada VUE-...`.
- `viajes.confirmar`: loguea el resumen.

## Parte C — Ejecutar la saga

```bash
# camino feliz
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "reserva-viaje", "variables": {"viajeId": "V-01", "destino": "cartagena"}}'

# falla el auto (lo último) -> compensa hotel y vuelo, en ese orden
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "reserva-viaje", "variables": {"viajeId": "V-02", "destino": "sinauto"}}'

# falla el hotel -> compensa solo el vuelo
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "reserva-viaje", "variables": {"viajeId": "V-03", "destino": "sinhotel"}}'

# falla el vuelo (lo primero) -> nada que compensar
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "reserva-viaje", "variables": {"viajeId": "V-04", "destino": "sinvuelo"}}'
```

✅ **Checkpoint C:** para V-02 los logs muestran las cancelaciones en orden **inverso** (hotel antes que vuelo... verifica: ¿o fue simultáneo? investiga qué garantiza el estándar) y las 4 instancias terminan en el end correcto en Operate. El `RegistroReservas` queda vacío para V-02/03/04 (expón `GET /reservas` para verificarlo).

## Parte D — Compensación que falla

Haz que `viajes.cancelar-hotel` lance `RuntimeException` las 2 primeras veces (contador en memoria). Ejecuta el caso `sinauto`.

✅ **Checkpoint D:** observa los reintentos del handler de compensación; la saga se completa igual. Ahora fuerza el agotamiento de retries: ¿qué ves en Operate? (incident **dentro de la compensación** — el operador termina el trabajo). Restaura el código.

## Parte E — Cancelación del cliente (event subprocess)

Agrega un **event subprocess interrumpiente** con message start `viaje-cancelado` (correlationKey `= viajeId`) cuyo cuerpo sea: compensation throw → end. Así el cliente puede cancelar en cualquier punto del proceso y se deshace lo que exista hasta ese momento.

Pruébalo: agrega un `Thread.sleep(10000)` temporal en `reservar-auto`, lanza una instancia y durante esos 10 s publica:

```bash
curl -X POST http://localhost:8080/v2/messages/correlation \
  -H "Content-Type: application/json" \
  -d '{"name": "viaje-cancelado", "correlationKey": "V-05"}'
```

✅ **Checkpoint E:** vuelo y hotel de V-05 se compensan aunque el proceso estaba a mitad de "reservar auto".

## Para reflexionar

1. La compensación de "cobrar" no puede ser "borrar el registro del cobro". ¿Qué es en el mundo real y qué implica para el diseño del worker?
2. ¿Qué preferirías para el e-commerce del Lab 6: la ruta explícita de liberación que hiciste, o compensaciones? ¿En qué punto (nº de pasos) se invierte la balanza?

## Archivos

- [`starter/`](starter/) — BPMN completo + workers con TODOs
- [`solucion/`](solucion/) — todo implementado (incluye Parte E)

→ Siguiente: [Módulo 8 — DMN y decisiones de negocio](../../guias/modulo-08-dmn-decisiones.md)
