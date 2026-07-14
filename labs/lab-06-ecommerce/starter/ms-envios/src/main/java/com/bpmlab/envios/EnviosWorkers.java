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

    /**
     * TODO Parte B.3 — Despachar: devuelve Map.of("guiaEnvio", "GUIA-" + pedidoId) y loguea.
     * Parte D.2 — agrega Thread.sleep(3000) para el experimento de escalado.
     */
    @JobWorker(type = "envios.despachar")
    public Map<String, Object> despachar(@Variable String pedidoId, @Variable String reservaId) {
        // TODO implementar
        return Map.of("guiaEnvio", "TODO");
    }
}
