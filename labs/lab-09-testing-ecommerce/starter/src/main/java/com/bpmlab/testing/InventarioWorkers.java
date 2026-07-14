package com.bpmlab.testing;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Copia de los workers de inventario del Lab 6 para practicar UNIT testing.
 * OJO: sin @Component a propósito — en los tests de proceso queremos mockear
 * "inventario.reservar", y un worker real conectado competiría con el mock.
 */
public class InventarioWorkers {

    private static final Logger log = LoggerFactory.getLogger(InventarioWorkers.class);

    private record Reserva(String sku, int cantidad) {}

    private final Map<String, Integer> stock = new HashMap<>(Map.of("AAA", 5, "BBB", 10));
    private final Map<String, Reserva> reservas = new HashMap<>();

    @JobWorker(type = "inventario.reservar")
    public synchronized Map<String, Object> reservar(@Variable String pedidoId,
                                                     @Variable String sku,
                                                     @Variable Integer cantidad) {
        String reservaId = "RSV-" + pedidoId;

        if (reservas.containsKey(reservaId)) {
            return Map.of("reservaId", reservaId);
        }

        int disponible = stock.getOrDefault(sku, 0);
        if (disponible < cantidad) {
            throw CamundaError.bpmnError("SIN_STOCK",
                    "Stock insuficiente de " + sku + " (hay " + disponible + ", piden " + cantidad + ")");
        }

        stock.put(sku, disponible - cantidad);
        reservas.put(reservaId, new Reserva(sku, cantidad));
        log.info("Reservadas {} unidades de {} (reserva {})", cantidad, sku, reservaId);
        return Map.of("reservaId", reservaId);
    }

    @JobWorker(type = "inventario.liberar")
    public synchronized void liberar(@Variable String reservaId) {
        Reserva reserva = reservas.remove(reservaId);
        if (reserva == null) {
            return;
        }
        stock.merge(reserva.sku(), reserva.cantidad(), Integer::sum);
    }

    public synchronized int disponible(String sku) {
        return stock.getOrDefault(sku, 0);
    }
}
