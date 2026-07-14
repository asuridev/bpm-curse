package com.bpmlab.creditos;

import io.camunda.client.CamundaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class SimulacionController {

    private final CamundaClient camunda;

    public SimulacionController(CamundaClient camunda) {
        this.camunda = camunda;
    }

    public record Simulacion(Integer score, Double ingresos, Double gastos,
                             Double montoSolicitado, Integer plazoMeses) {}

    /**
     * TODO Parte D — Evaluar la MISMA decisión desplegada, sin crear un proceso:
     *   1. calcula capacidadPago igual que el worker (extrae el cálculo si quieres reutilizarlo)
     *   2. var resultado = camunda.newEvaluateDecisionCommand()
     *          .decisionId("decision-credito")
     *          .variables(Map.of("score", ..., "capacidadPago", ...))
     *          .send().join();
     *   3. devuelve resultado.getDecisionOutput() (JSON con resultado y tasa)
     */
    @PostMapping("/simulaciones")
    public ResponseEntity<?> simular(@RequestBody Simulacion sim) {
        // TODO implementar
        return ResponseEntity.internalServerError().body("TODO: implementar Parte D");
    }
}
