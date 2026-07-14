package com.bpmlab.testing;

import io.camunda.client.CamundaClient;
import io.camunda.client.api.response.ProcessInstanceEvent;
import io.camunda.process.test.api.CamundaAssert;
import io.camunda.process.test.api.CamundaProcessTestContext;
import io.camunda.process.test.api.CamundaSpringProcessTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@CamundaSpringProcessTest
class ProcesoCompraTest {

    @Autowired
    CamundaClient client;

    @Autowired
    CamundaProcessTestContext testContext;

    private ProcessInstanceEvent crearCompra(String pedidoId, String sku, int cantidad,
                                             double total, String tarjeta) {
        return client.newCreateInstanceCommand()
                .bpmnProcessId("proceso-compra")
                .latestVersion()
                .variables(Map.of(
                        "pedidoId", pedidoId,
                        "sku", sku,
                        "cantidad", cantidad,
                        "total", total,
                        "tarjeta", tarjeta))
                .send().join();
    }

    // ---------- Parte A ----------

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

    // ---------- Parte B ----------

    @Test
    void sinStockNoCobraNiDespacha() {
        testContext.mockJobWorker("inventario.reservar")
                .thenThrowBpmnError("SIN_STOCK", "sin stock en test");

        var instancia = crearCompra("T-2", "AAA", 99, 100.0, "4111");

        CamundaAssert.assertThat(instancia)
                .isCompleted()
                .hasCompletedElements("End_SinStock")
                .hasNotActivatedElements("Task_Cobrar", "Task_Despachar");
    }

    @Test
    void pagoRechazadoLiberaStock() {
        AtomicReference<String> reservaLiberada = new AtomicReference<>();

        testContext.mockJobWorker("inventario.reservar").thenComplete(Map.of("reservaId", "RSV-T3"));
        testContext.mockJobWorker("pagos.cobrar").thenThrowBpmnError("PAGO_RECHAZADO", "tarjeta rechazada");
        testContext.mockJobWorker("inventario.liberar").withHandler((jobClient, job) -> {
            reservaLiberada.set((String) job.getVariablesAsMap().get("reservaId"));
            jobClient.newCompleteCommand(job).send().join();
        });

        var instancia = crearCompra("T-3", "AAA", 1, 100.0, "4110");

        CamundaAssert.assertThat(instancia)
                .isCompleted()
                .hasCompletedElements("Task_Liberar", "End_PagoRechazado")
                .hasNotActivatedElements("Task_Despachar");
        assertEquals("RSV-T3", reservaLiberada.get());
    }

    @Test
    void falloTecnicoDejaInstanciaViva() {
        testContext.mockJobWorker("inventario.reservar").thenComplete(Map.of("reservaId", "RSV-T4"));
        // pagos.cobrar sin worker: el job queda esperando -> desacoplamiento temporal

        var instancia = crearCompra("T-4", "AAA", 1, 100.0, "4111");

        CamundaAssert.assertThat(instancia)
                .isActive()
                .hasActiveElements("Task_Cobrar");
    }

    // ---------- Parte C ----------

    @Test
    void contratoDeVariablesDelProceso() {
        testContext.mockJobWorker("inventario.reservar").thenComplete(Map.of("reservaId", "RSV-T5"));
        testContext.mockJobWorker("pagos.cobrar").thenComplete(Map.of("transaccionId", "TX-T5"));
        testContext.mockJobWorker("envios.despachar").thenComplete(Map.of("guiaEnvio", "GUIA-T5"));

        var instancia = crearCompra("T-5", "AAA", 1, 100.0, "4111");

        // Estas tres variables son el contrato público del proceso (módulo 6):
        // si un worker renombra su salida, este test debe fallar.
        CamundaAssert.assertThat(instancia)
                .isCompleted()
                .hasVariable("reservaId", "RSV-T5")
                .hasVariable("transaccionId", "TX-T5")
                .hasVariable("guiaEnvio", "GUIA-T5");
    }
}
