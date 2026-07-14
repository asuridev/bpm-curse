# Lab 9 — Suite de tests para el proceso de e-commerce

**Módulo:** 9 · **Duración estimada:** 3-4 h · **Código Java:** sí (tests)

## Objetivo

Construir la suite de tests del `proceso-compra` del Lab 6 con Camunda Process Test: camino feliz, rutas de error, contrato de variables, y tests unitarios de los workers sin motor.

## Requisito

**Docker Desktop corriendo** (CPT levanta el motor en contenedores). No necesitas c8run para ejecutar los tests — es un motor efímero por suite.

## El proyecto

`starter/` es una copia del **orquestador** del Lab 6 (con el BPMN `proceso-compra`) más:

- dependencia `camunda-process-test-spring` en scope test
- `src/test/java/.../ProcesoCompraTest.java` con la estructura y los tests **en TODO**
- `src/test/java/.../InventarioWorkersUnitTest.java` (unit puro, también con TODOs) — copia de la clase de workers de inventario para practicar el unit testing de workers

## Parte A — Primer test verde (dado)

El starter trae un test resuelto de ejemplo:

```java
@Test
void caminoFelizTerminaDespachado() {
    testContext.mockJobWorker("inventario.reservar").thenComplete(Map.of("reservaId", "RSV-T1"));
    testContext.mockJobWorker("pagos.cobrar").thenComplete(Map.of("transaccionId", "TX-T1"));
    testContext.mockJobWorker("envios.despachar").thenComplete(Map.of("guiaEnvio", "GUIA-T1"));

    var instancia = crearCompra("T-1", "AAA", 1, 100.0, "4111");

    CamundaAssert.assertThat(instancia)
            .isCompleted()
            .hasCompletedElements("Task_Reservar", "Task_Cobrar", "Task_Despachar")
            .hasVariable("guiaEnvio", "GUIA-T1");
}
```

Ejecuta `mvn test` y confirma que pasa (la primera vez tarda: descarga imágenes).

✅ **Checkpoint A:** `caminoFelizTerminaDespachado` en verde.

## Parte B — Rutas de error (TODOs 1-3)

Implementa:

1. **`sinStockNoCobraNiDespacha`**: mock de `inventario.reservar` con `.thenThrowBpmnError("SIN_STOCK", ...)`. Aserciona: completada, terminó por `End_SinStock`, y **`hasNotActivatedElements("Task_Cobrar", "Task_Despachar")`**.
2. **`pagoRechazadoLiberaStock`**: reservar OK, `pagos.cobrar` lanza `PAGO_RECHAZADO`. Aserciona que `Task_Liberar` se completó y el fin fue `End_PagoRechazado`. Extra: verifica con un mock `.withHandler(...)` que `inventario.liberar` recibió el `reservaId` correcto.
3. **`falloTecnicoDejaInstanciaViva`**: mockea `pagos.cobrar` con un handler que haga `fail` sin retries... o más simple: **no mockees** `pagos.cobrar` (nadie atiende el job) y aserciona `isActive()` + `hasActiveElements("Task_Cobrar")` — así documentas el comportamiento "espera resiliente" del Lab 6 Parte D.

✅ **Checkpoint B:** 4 tests en verde.

## Parte C — Contrato de variables (TODO 4)

**`contratoDeVariablesDelProceso`**: camino feliz mockeado, y asercionar que al final existen exactamente las variables de contrato: `reservaId`, `transaccionId`, `guiaEnvio` (con `hasVariableNames(...)` o aserciones individuales). Ahora renombra temporalmente en el mock la salida `guiaEnvio` → `guia` y ve el test fallar: acabas de proteger el contrato del módulo 6.

✅ **Checkpoint C:** test en verde (y lo viste fallar cuando rompiste el contrato).

## Parte D — Unit tests de workers sin motor (TODOs 5-6)

En `InventarioWorkersUnitTest` (sin Spring, sin Docker, sin nada):

5. **`reservaDescuentaStock`**: `new InventarioWorkers()`, llama `reservar("P1","AAA",2)` y aserciona el `Map` devuelto y el stock restante.
6. **`sinStockLanzaBpmnError`**: pide 99 y aserciona que lanza la excepción de `CamundaError.bpmnError` con code `SIN_STOCK` (captúrala con `assertThrows` y revisa el código de error).

Nota cómo estos corren en milisegundos: la mayoría de tu lógica debe testearse aquí.

✅ **Checkpoint D:** suite completa en verde con `mvn test`.

## Parte E — Ejercicio de regresión real

Introduce este bug en el BPMN: invierte la condición del... no, mejor: cambia el error code del boundary `SIN_STOCK` por `SINSTOCK` (typo realista). Corre la suite. ¿Qué test lo detecta y con qué mensaje? Revierte.

✅ **Checkpoint E:** identificaste el test guardián y entiendes su valor: puedes refactorizar el diagrama sin miedo.

## Para reflexionar

1. ¿Qué tests agregarías si el proceso tuviera el event-based gateway con timeout del Lab 4? Escríbelos con `increaseTime`.
2. ¿Correrías los workers reales (sin mocks) en esta suite? ¿Cuándo sí y cuándo no?

## Archivos

- [`starter/`](starter/) — proyecto con test de ejemplo + TODOs
- [`solucion/`](solucion/) — suite completa

→ Siguiente: [Módulo 10 — Despliegue Self-Managed y operación](../../guias/modulo-10-self-managed.md)
