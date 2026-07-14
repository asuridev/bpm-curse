package com.bpmlab.generador;

import io.camunda.client.CamundaClient;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

/**
 * Genera carga: crea N instancias de "proceso-carga" a razón de R por segundo
 * y espera (por polling del generador, no del motor) a que el total se complete.
 *
 * Uso: mvn -pl generador exec:java -Dexec.args="300 10"   (300 instancias, 10/s)
 */
public class GeneradorCarga {

    public static void main(String[] args) throws Exception {
        int total = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        int porSegundo = args.length > 1 ? Integer.parseInt(args[1]) : 10;

        try (CamundaClient client = CamundaClient.newClientBuilder()
                .grpcAddress(URI.create("http://localhost:26500"))
                .restAddress(URI.create("http://localhost:8080"))
                .usePlaintext()
                .build()) {

            System.out.printf("Creando %d instancias a %d/s...%n", total, porSegundo);
            Instant inicio = Instant.now();
            CountDownLatch pendientes = new CountDownLatch(total);

            for (int i = 0; i < total; i++) {
                CompletableFuture<?> f = client.newCreateInstanceCommand()
                        .bpmnProcessId("proceso-carga")
                        .latestVersion()
                        .variables(Map.of("loteId", "L-" + i))
                        // withResult: el future completa cuando la INSTANCIA termina
                        .withResult()
                        .requestTimeout(Duration.ofMinutes(10))
                        .send()
                        .toCompletableFuture();
                f.whenComplete((ok, err) -> pendientes.countDown());

                if ((i + 1) % porSegundo == 0) {
                    Thread.sleep(1000);
                }
            }

            System.out.println("Instancias creadas. Esperando a que el worker las drene...");
            pendientes.await();
            Duration duracion = Duration.between(inicio, Instant.now());
            System.out.printf("✔ %d instancias completadas en %d s (%.1f/s)%n",
                    total, duracion.toSeconds(), total / (double) Math.max(1, duracion.toSeconds()));
        }
    }
}
