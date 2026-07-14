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

    // ---------- Parte A: ejemplo resuelto ----------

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
        // TODO 1: mock inventario.reservar -> thenThrowBpmnError("SIN_STOCK", ...)
        //         crear compra, asercionar isCompleted + End_SinStock completado
        //         + hasNotActivatedElements("Task_Cobrar", "Task_Despachar")
    }

    @Test
    void pagoRechazadoLiberaStock() {
        // TODO 2: reservar OK, pagos.cobrar -> PAGO_RECHAZADO,
        //         mock inventario.liberar y asercionar Task_Liberar completada + End_PagoRechazado
    }

    @Test
    void falloTecnicoDejaInstanciaViva() {
        // TODO 3: NO mockear pagos.cobrar (nadie atiende el job);
        //         mock solo inventario.reservar; asercionar isActive + hasActiveElements("Task_Cobrar")
    }

    // ---------- Parte C ----------

    @Test
    void contratoDeVariablesDelProceso() {
        // TODO 4: camino feliz mockeado y aserciones sobre reservaId, transaccionId y guiaEnvio
    }
}
