package com.bpmlab.envios;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class EnviosWorkers {

    private static final Logger log = LoggerFactory.getLogger(EnviosWorkers.class);

    @JobWorker(type = "envios.despachar")
    public Map<String, Object> despachar(@Variable String pedidoId, @Variable String reservaId) {
        // Parte D.2: agrega Thread.sleep(3000) aquí para el experimento de escalado
        String guiaEnvio = "GUIA-" + pedidoId;   // clave natural -> idempotente
        log.info("Pedido {} despachado con guía {} (reserva {})", pedidoId, guiaEnvio, reservaId);
        return Map.of("guiaEnvio", guiaEnvio);
    }
}
