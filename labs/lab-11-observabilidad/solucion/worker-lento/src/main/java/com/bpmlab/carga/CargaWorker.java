package com.bpmlab.carga;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CargaWorker {

    private static final Logger log = LoggerFactory.getLogger(CargaWorker.class);

    private final MeterRegistry registry;
    private final Timer duracion;

    public CargaWorker(MeterRegistry registry) {
        this.registry = registry;
        this.duracion = Timer.builder("negocio_trabajo_duracion")
                .description("Duración del trabajo simulado")
                .publishPercentileHistogram()
                .register(registry);
    }

    @JobWorker(type = "carga.trabajo")
    public void trabajar(@Variable String loteId) throws Exception {
        try {
            duracion.recordCallable(() -> {
                try {
                    Thread.sleep(200);   // el "servicio externo lento"
                    // Parte E: descomenta para el simulacro de incidente (10% de error)
                    // if (Math.random() < 0.10) throw new RuntimeException("fallo simulado");
                    return null;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
            registry.counter("negocio_trabajos_procesados_total", "resultado", "ok").increment();
        } catch (Exception e) {
            registry.counter("negocio_trabajos_procesados_total", "resultado", "error").increment();
            throw e;
        }
    }
}
