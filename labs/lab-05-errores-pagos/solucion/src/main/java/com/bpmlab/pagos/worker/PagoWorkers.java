package com.bpmlab.pagos.worker;

import com.bpmlab.pagos.psp.PspSimulado;
import com.bpmlab.pagos.psp.PspSimulado.PspTransitorioException;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class PagoWorkers {

    private static final Logger log = LoggerFactory.getLogger(PagoWorkers.class);

    private final PspSimulado psp;

    public PagoWorkers(PspSimulado psp) {
        this.psp = psp;
    }

    @JobWorker(type = "pagos.capturar")
    public Map<String, Object> capturar(ActivatedJob job,
                                        @Variable String pedidoId,
                                        @Variable String tarjeta,
                                        @Variable Double total) {
        log.info("Capturando pago del pedido {} ({} retries restantes)", pedidoId, job.getRetries());

        PspSimulado.ResultadoPago resultado;
        try {
            resultado = psp.capturar(pedidoId, tarjeta, total);
        } catch (PspTransitorioException e) {
            // Parte C: fallo transitorio -> reintento controlado con backoff de 5 s
            throw CamundaError.jobError(
                    "PSP no disponible: " + e.getMessage(),
                    Map.of(),
                    job.getRetries() - 1,
                    Duration.ofSeconds(5));
        }
        // Cualquier otra excepción (p. ej. IllegalStateException del caso '9')
        // sale sin capturar: fail con retries-1; al agotar retries -> incident.

        if (resultado.rechazado()) {
            // Parte B: error de negocio -> lo captura el error boundary event
            throw CamundaError.bpmnError("PAGO_RECHAZADO", resultado.motivo(),
                    Map.of("motivoRechazo", resultado.motivo()));
        }

        log.info("Pago capturado: {}", resultado.transaccionId());
        return Map.of("transaccionId", resultado.transaccionId());
    }

    @JobWorker(type = "pagos.notificar-rechazo")
    public void notificarRechazo(@Variable String pedidoId, @Variable String motivoRechazo) {
        log.info("Notificando rechazo del pedido {}: {}", pedidoId, motivoRechazo);
    }

    @JobWorker(type = "pagos.recibo")
    public void emitirRecibo(@Variable String pedidoId, @Variable String transaccionId) {
        log.info("Recibo emitido para pedido {} (tx {})", pedidoId, transaccionId);
    }

    @JobWorker(type = "pagos.recordatorio")
    public void recordatorio(@Variable String pedidoId) {
        log.info("RECORDATORIO: el recibo del pedido {} sigue pendiente", pedidoId);
    }
}
