package com.bpmlab.pedidos.api;

import io.camunda.client.CamundaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class PedidoController {

    private final CamundaClient camunda;

    public PedidoController(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public record NuevoPedido(String pedidoId, Double total) {}
    public record WebhookPago(String pedidoId, Double montoPagado) {}

    /**
     * TODO Parte B — Iniciar una instancia de "proceso-pedido".
     * Usa camunda.newCreateInstanceCommand()
     *   .bpmnProcessId("proceso-pedido").latestVersion()
     *   .variables(...)  con pedidoId y total
     *   .send().join()
     * Devuelve 202 Accepted con el processInstanceKey.
     */
    @PostMapping("/pedidos")
    public ResponseEntity<?> crear(@RequestBody NuevoPedido pedido) {
        // TODO implementar
        return ResponseEntity.internalServerError().body("TODO: implementar Parte B");
    }

    /**
     * TODO Parte C — Correlacionar la confirmación de pago.
     * Usa camunda.newPublishMessageCommand()
     *   .messageName("pago-confirmado")
     *   .correlationKey(...)
     *   .timeToLive(Duration.ofMinutes(10))
     *   .variables(...) con montoPagado
     *   .send().join()
     */
    @PostMapping("/pagos/webhook")
    public ResponseEntity<?> webhookPago(@RequestBody WebhookPago pago) {
        // TODO implementar
        return ResponseEntity.internalServerError().body("TODO: implementar Parte C");
    }

    // TODO Parte E — DELETE /pedidos/{id} que publique el mensaje "pedido-cancelado"
}
