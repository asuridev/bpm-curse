package com.bpmlab.orquestador;

import io.camunda.client.CamundaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class CompraController {

    private final CamundaClient camunda;

    public CompraController(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public record NuevaCompra(String pedidoId, String sku, Integer cantidad, Double total, String tarjeta) {}

    @PostMapping("/compras")
    public ResponseEntity<?> comprar(@RequestBody NuevaCompra compra) {
        var instancia = camunda.newCreateInstanceCommand()
                .bpmnProcessId("proceso-compra")
                .latestVersion()
                .variables(Map.of(
                        "pedidoId", compra.pedidoId(),
                        "sku", compra.sku(),
                        "cantidad", compra.cantidad(),
                        "total", compra.total(),
                        "tarjeta", compra.tarjeta()))
                .send().join();

        return ResponseEntity.accepted().body(Map.of(
                "pedidoId", compra.pedidoId(),
                "processInstanceKey", instancia.getProcessInstanceKey()));
    }
}
