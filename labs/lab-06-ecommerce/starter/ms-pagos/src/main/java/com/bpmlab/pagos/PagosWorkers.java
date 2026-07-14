package com.bpmlab.pagos;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PagosWorkers {

    private static final Logger log = LoggerFactory.getLogger(PagosWorkers.class);

    /**
     * TODO Parte B.2 — Cobrar.
     *  - tarjeta terminada en '0' -> CamundaError.bpmnError("PAGO_RECHAZADO", mensaje, ...)
     *  - si no -> devolver Map.of("transaccionId", "TX-" + pedidoId) (idempotente por clave natural)
     */
    @JobWorker(type = "pagos.cobrar")
    public Map<String, Object> cobrar(@Variable String pedidoId,
                                      @Variable Double total,
                                      @Variable String tarjeta) {
        // TODO implementar
        return Map.of("transaccionId", "TODO");
    }
}
