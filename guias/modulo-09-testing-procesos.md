# Módulo 9 — Testing de procesos

## Objetivos de aprendizaje

1. Definir la pirámide de tests para soluciones de procesos: unit (workers) → proceso (CPT) → integración.
2. Usar **Camunda Process Test (CPT)** con Spring: `@CamundaSpringProcessTest`, `CamundaAssert`.
3. Mockear workers y manipular el reloj para probar timers sin esperar.
4. Probar rutas de error, mensajes y decisiones DMN.

## 1. La pirámide adaptada a procesos

| Nivel | Qué prueba | Herramienta | Velocidad |
|---|---|---|---|
| **Unit** | La lógica de cada worker como método Java (sin motor) | JUnit + Mockito de toda la vida | ms |
| **Proceso** | Que el BPMN recorre las rutas correctas: gateways, errores, timers, mensajes | **Camunda Process Test** (levanta un motor real en Docker) | s |
| **Integración/E2E** | Proceso + workers reales + servicios reales | CPT con tus workers activos, o entorno de staging | min |

Los workers se prueban **sin** Camunda: `new RegistroWorkers().validar(usuario)` es un método normal — asercionas el `Map` devuelto o el `CamundaError` lanzado. El motor no aporta nada a ese test.

Lo que SÍ necesita motor: "¿con `emailValido=false` el token va al end `Rechazado`?", "¿el timer de 2 días dispara la escalación?". Para eso existe CPT.

## 2. Camunda Process Test: setup

```xml
<dependency>
  <groupId>io.camunda</groupId>
  <artifactId>camunda-process-test-spring</artifactId>
  <version>8.8.3</version>
  <scope>test</scope>
</dependency>
```

```java
@SpringBootTest
@CamundaSpringProcessTest      // levanta un motor efímero (requiere Docker corriendo)
class ProcesoCompraTest {

    @Autowired CamundaClient client;              // apunta al motor de test
    @Autowired CamundaProcessTestContext testContext;
}
```

Cada test corre contra un runtime limpio: nada de estado compartido entre tests, nada de c8run en paralelo. Tus `@JobWorker` de la app **se conectan solos** a ese motor (es un `@SpringBootTest`), lo que te da tests de integración reales; si no quieres ejecutar los reales, los mockeas (abajo).

## 3. El patrón de un test de proceso

```java
@Test
void compraSinStockTerminaRechazada() {
    // given: mock del worker (no ejecuta ms-inventario real)
    testContext.mockJobWorker("inventario.reservar")
               .thenThrowBpmnError("SIN_STOCK", "sin stock");

    // when
    var instancia = client.newCreateInstanceCommand()
            .bpmnProcessId("proceso-compra").latestVersion()
            .variables(Map.of("pedidoId", "T-1", "sku", "AAA", "cantidad", 99))
            .send().join();

    // then
    CamundaAssert.assertThat(instancia)
            .isCompleted()
            .hasCompletedElements("Task_Reservar")   // por id o nombre
            .hasNotActivatedElements("Task_Cobrar")  // ¡no se cobró!
            .hasCompletedElements("End_SinStock");
}
```

Las tres herramientas del kit:

- **`CamundaAssert.assertThat(instancia)`**: `isCompleted()`, `isActive()`, `hasCompletedElements(...)`, `hasActiveElements(...)`, `hasVariable("total", 100)`, `hasTerminatedElements(...)`.
- **`testContext.mockJobWorker("type")`**: `.thenComplete()`, `.thenComplete(Map.of(...))` (variables de salida), `.thenThrowBpmnError(code, msg)`, o `.withHandler((jobClient, job) -> ...)` para lógica de mock a medida.
- **`testContext.increaseTime(Duration.ofDays(2))`**: adelanta el reloj del motor → los timers de días disparan en milisegundos. Es la única forma sana de probar timeouts.

Y para user tasks y mensajes, usa el propio `client`: buscar/completar la user task por la API, o `newPublishMessageCommand()` para simular el webhook.

## 4. Qué merece test (checklist por proceso)

1. **Camino feliz** end-to-end con todos los workers mockeados con salidas realistas.
2. **Cada ruta de gateway** (una por condición + el default).
3. **Cada error BPMN declarado**: que el boundary lo capture y la ruta alternativa corra.
4. **Cada timer**: con `increaseTime`, verificar la escalación/cancelación.
5. **Cada mensaje**: publicado antes y después de que el proceso espere (buffering).
6. **DMN**: casos límite de cada regla — puedes evaluar la decisión directamente con `newEvaluateDecisionCommand` en el test, sin proceso.
7. **Regresión de contrato**: nombres de variables producidas/consumidas (si renombras `reservaId`, un test debe gritar).

Antipatrón: testear que "el BPMN tiene 7 tareas" o aserciones estructurales del XML. Prueba **comportamiento** (rutas y variables), no dibujo — el diagrama va a cambiar de forma sin cambiar semántica.

## 5. CI/CD

- CPT necesita Docker en el runner de CI (Testcontainers-friendly: GitHub Actions/GitLab lo traen).
- Los tests de proceso son la red de seguridad para **modificar el BPMN con confianza** — el diagrama deja de ser "intocable porque quién sabe qué rompe".
- Pipeline típico: `mvn test` (unit + proceso) → deploy del BPMN a staging → smoke E2E → producción.

## Autoevaluación

1. ¿Por qué probar la lógica de un worker con CPT es desperdicio, y probar un gateway sin motor es imposible?
2. Escribe (mentalmente) el test del Lab 4: "si el pago no llega en 5 min, el pedido se cancela" — ¿qué mockeas, qué adelantas, qué asercionas?
3. ¿Cómo pruebas el buffering de mensajes (mensaje llega antes que el catch event)?
4. ¿Qué test habría detectado el ejercicio D.3 del Lab 6 (renombrar la variable de salida de `pagos.cobrar`)?
5. ¿Por qué cada test debe crear su propia instancia y no reusar una compartida?

## Siguiente paso

→ [Lab 9: Suite de tests para el proceso de e-commerce](../labs/lab-09-testing-ecommerce/LAB.md)
