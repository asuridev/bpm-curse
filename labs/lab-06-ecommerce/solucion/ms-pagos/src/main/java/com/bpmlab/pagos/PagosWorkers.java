package com.bpmlab.pagos;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PagosWorkers {

    private static final Logger log = LoggerFactory.getLogger(PagosWorkers.class);

    // pedidoId -> transaccionId: idempotencia ante reintentos del job
    private final ConcurrentHashMap<String, String> transacciones = new ConcurrentHashMap<>();

    @JobWorker(type = "pagos.cobrar")
    public Map<String, Object> cobrar(@Variable String pedidoId,
                                      @Variable Double total,
                                      @Variable String tarjeta) {
        if (tarjeta != null && tarjeta.endsWith("0")) {
            throw CamundaError.bpmnError("PAGO_RECHAZADO",
                    "Tarjeta rechazada para el pedido " + pedidoId,
                    Map.of("motivoFallo", "PAGO_RECHAZADO"));
        }

        String transaccionId = transacciones.computeIfAbsent(pedidoId, id -> {
            log.info("Cobrando {} del pedido {}", total, id);
            return "TX-" + id;
        });
        return Map.of("transaccionId", transaccionId);
    }
}
