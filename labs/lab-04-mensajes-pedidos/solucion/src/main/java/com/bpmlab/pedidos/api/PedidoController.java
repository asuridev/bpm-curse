package com.bpmlab.pedidos.api;

import io.camunda.client.CamundaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
public class PedidoController {

    private final CamundaClient camunda;

    public PedidoController(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public record NuevoPedido(String pedidoId, Double total) {}
    public record WebhookPago(String pedidoId, Double montoPagado) {}

    @PostMapping("/pedidos")
    public ResponseEntity<?> crear(@RequestBody NuevoPedido pedido) {
        var instancia = camunda.newCreateInstanceCommand()
                .bpmnProcessId("proceso-pedido")
                .latestVersion()
                .variables(Map.of(
                        "pedidoId", pedido.pedidoId(),
                        "total", pedido.total()))
                .send().join();

        return ResponseEntity.accepted().body(Map.of(
                "pedidoId", pedido.pedidoId(),
                "processInstanceKey", instancia.getProcessInstanceKey()));
    }

    @PostMapping("/pagos/webhook")
    public ResponseEntity<?> webhookPago(@RequestBody WebhookPago pago) {
        camunda.newPublishMessageCommand()
                .messageName("pago-confirmado")
                .correlationKey(pago.pedidoId())
                // messageId idempotente: si el PSP reintenta el webhook, Zeebe deduplica
                .messageId("pago-" + pago.pedidoId())
                .timeToLive(Duration.ofMinutes(10))
                .variables(Map.of("montoPagado", pago.montoPagado()))
                .send().join();

        return ResponseEntity.accepted().body(Map.of("estado", "mensaje publicado"));
    }

    // Parte E — cancelación por el cliente mientras se espera el pago
    @DeleteMapping("/pedidos/{pedidoId}")
    public ResponseEntity<?> cancelar(@PathVariable String pedidoId) {
        camunda.newPublishMessageCommand()
                .messageName("pedido-cancelado")
                .correlationKey(pedidoId)
                .timeToLive(Duration.ZERO)   // solo si la instancia está esperando
                .send().join();

        return ResponseEntity.accepted().body(Map.of("estado", "cancelación solicitada"));
    }
}
