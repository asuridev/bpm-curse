package com.bpmlab.registro.worker;

import com.bpmlab.registro.model.Usuario;
import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.annotation.VariablesAsType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RegistroWorkers {

    private static final Logger log = LoggerFactory.getLogger(RegistroWorkers.class);

    // "Base de datos" en memoria: email -> usuarioId (clave natural para idempotencia, Parte D)
    private final ConcurrentHashMap<String, String> cuentas = new ConcurrentHashMap<>();

    @JobWorker(type = "registro.validar")
    public Map<String, Object> validar(@VariablesAsType Usuario usuario) {
        log.info("Validando usuario {}", usuario);

        if (usuario.email() == null || !usuario.email().contains("@")) {
            return Map.of("emailValido", false, "motivoRechazo", "Email sin formato válido");
        }
        if (usuario.edad() == null || usuario.edad() < 18) {
            return Map.of("emailValido", false, "motivoRechazo", "Debe ser mayor de edad");
        }
        return Map.of("emailValido", true);
    }

    @JobWorker(type = "registro.crear")
    public Map<String, Object> crearCuenta(@VariablesAsType Usuario usuario) {
        // computeIfAbsent garantiza idempotencia: si el job se reintenta, devuelve el mismo id
        String usuarioId = cuentas.computeIfAbsent(usuario.email(), email -> {
            String id = "U-" + UUID.randomUUID();
            log.info("Cuenta creada: {} para {}", id, email);
            return id;
        });
        log.info("usuarioId resuelto: {}", usuarioId);
        return Map.of("usuarioId", usuarioId);
    }

    @JobWorker(type = "registro.email")
    public void enviarEmail(@Variable String email, @Variable String usuarioId) {
        if (email.endsWith("@falla.com")) {
            // Parte C: fallo técnico simulado -> consume un retry; con 0 retries genera incident
            throw new RuntimeException("SMTP caído");
        }
        log.info("Email de bienvenida enviado a {} (usuario {})", email, usuarioId);
    }
}
