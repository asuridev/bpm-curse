package com.bpmlab.creditos;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Component
public class CreditoWorkers {

    private static final Logger log = LoggerFactory.getLogger(CreditoWorkers.class);

    /**
     * Prepara el input de la decisión DMN: la lógica de CÁLCULO es Java,
     * la lógica de DECISIÓN es la tabla. capacidadPago = (ingresos - gastos) / cuotaEstimada.
     */
    @JobWorker(type = "creditos.capacidad")
    public Map<String, Object> capacidad(@Variable Double ingresos,
                                         @Variable Double gastos,
                                         @Variable Double montoSolicitado,
                                         @Variable Integer plazoMeses) {
        double cuotaEstimada = montoSolicitado / plazoMeses;
        double capacidad = BigDecimal.valueOf((ingresos - gastos) / cuotaEstimada)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        log.info("Cuota estimada {} -> capacidadPago {}", cuotaEstimada, capacidad);
        return Map.of("capacidadPago", capacidad);
    }

    @JobWorker(type = "creditos.desembolsar")
    public void desembolsar(@Variable String solicitudId) {
        log.info("💸 Desembolsando crédito de la solicitud {}", solicitudId);
    }

    @JobWorker(type = "creditos.notificar-rechazo")
    public void notificarRechazo(@Variable String solicitudId) {
        log.info("Solicitud {} rechazada; notificando al cliente", solicitudId);
    }
}
