package com.bpmlab.inventario;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.exception.CamundaError;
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

    private record Reserva(String sku, int cantidad) {}

    private final Map<String, Integer> stock = new HashMap<>(Map.of("AAA", 5, "BBB", 10));
    // reservaId -> reserva; la clave natural "RSV-" + pedidoId hace idempotentes reservar/liberar
    private final Map<String, Reserva> reservas = new HashMap<>();

    @JobWorker(type = "inventario.reservar")
    public synchronized Map<String, Object> reservar(@Variable String pedidoId,
                                                     @Variable String sku,
                                                     @Variable Integer cantidad) {
        String reservaId = "RSV-" + pedidoId;

        if (reservas.containsKey(reservaId)) {
            log.info("Reserva {} ya existía (reintento del job), reutilizando", reservaId);
            return Map.of("reservaId", reservaId);
        }

        int disponible = stock.getOrDefault(sku, 0);
        if (disponible < cantidad) {
            throw CamundaError.bpmnError("SIN_STOCK",
                    "Stock insuficiente de " + sku + " (hay " + disponible + ", piden " + cantidad + ")",
                    Map.of("motivoFallo", "SIN_STOCK"));
        }

        stock.put(sku, disponible - cantidad);
        reservas.put(reservaId, new Reserva(sku, cantidad));
        log.info("Reservadas {} unidades de {} (reserva {}). Quedan {}", cantidad, sku, reservaId, stock.get(sku));
        return Map.of("reservaId", reservaId);
    }

    @JobWorker(type = "inventario.liberar")
    public synchronized void liberar(@Variable String reservaId) {
        Reserva reserva = reservas.remove(reservaId);
        if (reserva == null) {
            log.info("Reserva {} ya liberada (reintento), nada que hacer", reservaId);
            return;
        }
        stock.merge(reserva.sku(), reserva.cantidad(), Integer::sum);
        log.info("Liberadas {} unidades de {} (reserva {}). Stock: {}",
                reserva.cantidad(), reserva.sku(), reservaId, stock.get(reserva.sku()));
    }

    @GetMapping("/stock/{sku}")
    public synchronized Map<String, Object> consultar(@PathVariable String sku) {
        return Map.of("sku", sku, "disponible", stock.getOrDefault(sku, 0));
    }
}
