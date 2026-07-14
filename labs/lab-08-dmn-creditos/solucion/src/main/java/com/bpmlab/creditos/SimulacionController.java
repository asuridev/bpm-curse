package com.bpmlab.creditos;

import io.camunda.client.CamundaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@RestController
public class SimulacionController {

    private final CamundaClient camunda;

    public SimulacionController(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public record Simulacion(Integer score, Double ingresos, Double gastos,
                             Double montoSolicitado, Integer plazoMeses) {}

    @PostMapping("/simulaciones")
    public ResponseEntity<?> simular(@RequestBody Simulacion sim) {
        double cuotaEstimada = sim.montoSolicitado() / sim.plazoMeses();
        double capacidadPago = BigDecimal.valueOf((sim.ingresos() - sim.gastos()) / cuotaEstimada)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();

        var evaluacion = camunda.newEvaluateDecisionCommand()
                .decisionId("decision-credito")
                .variables(Map.of(
                        "score", sim.score(),
                        "capacidadPago", capacidadPago))
                .send().join();

        return ResponseEntity.ok(Map.of(
                "capacidadPago", capacidadPago,
                "decision", evaluacion.getDecisionOutput()));
    }
}
