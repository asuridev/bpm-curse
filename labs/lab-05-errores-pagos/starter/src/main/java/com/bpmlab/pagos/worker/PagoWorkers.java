package com.bpmlab.pagos.worker;

import com.bpmlab.pagos.psp.PspSimulado;
import com.bpmlab.pagos.psp.PspSimulado.PspTransitorioException;
import io.camunda.client.api.response.ActivatedJob;
import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PagoWorkers {

    private static final Logger log = LoggerFactory.getLogger(PagoWorkers.class);

    private final PspSimulado psp;

    public PagoWorkers(PspSimulado psp) {
        this.psp = psp;
    }

    /**
     * TODO Parte B — si el resultado viene rechazado, lanza
     *   CamundaError.bpmnError("PAGO_RECHAZADO", motivo, Map.of("motivoRechazo", motivo))
     * TODO Parte C — si el PSP lanza PspTransitorioException, lanza
     *   CamundaError.jobError("PSP no disponible", Map.of(), job.getRetries() - 1, Duration.ofSeconds(5))
     * (cualquier otra excepción déjala salir: consumirá retries y terminará en incident)
     */
    @JobWorker(type = "pagos.capturar")
    public Map<String, Object> capturar(ActivatedJob job,
                                        @Variable String pedidoId,
                                        @Variable String tarjeta,
                                        @Variable Double total) {
        log.info("Capturando pago del pedido {} (intento con {} retries restantes)", pedidoId, job.getRetries());

        PspSimulado.ResultadoPago resultado = psp.capturar(pedidoId, tarjeta, total);
        // TODO manejar rechazo y PspTransitorioException según lo de arriba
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
