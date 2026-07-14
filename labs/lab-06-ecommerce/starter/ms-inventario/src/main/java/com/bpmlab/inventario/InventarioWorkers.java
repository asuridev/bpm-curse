package com.bpmlab.inventario;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@Component
@RestController
public class InventarioWorkers {

    private static final Logger log = LoggerFactory.getLogger(InventarioWorkers.class);

    private final Map<String, Integer> stock = new HashMap<>(Map.of("AAA", 5, "BBB", 10));

    /**
     * TODO Parte B.1 — Reservar stock.
     *  - reservaId = "RSV-" + pedidoId (clave natural; si ya existe la reserva, reutilízala: idempotencia)
     *  - sin stock suficiente -> CamundaError.bpmnError("SIN_STOCK", mensaje, Map.of("motivoFallo","SIN_STOCK"))
     *  - con stock -> descuenta, registra la reserva y devuelve Map.of("reservaId", reservaId)
     */
    @JobWorker(type = "inventario.reservar")
    public synchronized Map<String, Object> reservar(@Variable String pedidoId,
                                                     @Variable String sku,
                                                     @Variable Integer cantidad) {
        // TODO implementar
        return Map.of("reservaId", "TODO");
    }

    /**
     * TODO Parte B.1 — Liberar la reserva (reponer stock). Idempotente: si ya se liberó, no hagas nada.
     */
    @JobWorker(type = "inventario.liberar")
    public synchronized void liberar(@Variable String reservaId) {
        // TODO implementar
    }

    @GetMapping("/stock/{sku}")
    public synchronized Map<String, Object> consultar(@PathVariable String sku) {
        return Map.of("sku", sku, "disponible", stock.getOrDefault(sku, 0));
    }
}
