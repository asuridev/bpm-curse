package com.bpmlab.carga;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CargaWorker {

    private static final Logger log = LoggerFactory.getLogger(CargaWorker.class);

    private final MeterRegistry registry;

    public CargaWorker(MeterRegistry registry) {
        this.registry = registry;
    }

    /**
     * Simula un servicio I/O-bound de 200 ms.
     *
     * TODO Parte D — instrumentar con Micrometer:
     *   - Counter "negocio_trabajos_procesados_total" con tag resultado=ok|error
     *   - Timer   "negocio_trabajo_duracion" alrededor de la lógica
     * (usa registry.counter(...) y Timer.builder(...).publishPercentileHistogram().register(registry))
     *
     * TODO Parte E — hacer que ~10% lance RuntimeException para el simulacro de incidente.
     */
    @JobWorker(type = "carga.trabajo")
    public void trabajar(@Variable String loteId) throws InterruptedException {
        Thread.sleep(200);   // el "servicio externo lento"
        if (log.isDebugEnabled()) {
            log.debug("Trabajo del lote {} completado", loteId);
        }
    }
}
