package com.bpmlab.registro.worker;

import com.bpmlab.registro.model.Usuario;
import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.annotation.VariablesAsType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RegistroWorkers {

    private static final Logger log = LoggerFactory.getLogger(RegistroWorkers.class);

    /**
     * TODO Parte B.1 — Validar los datos del usuario.
     * Reglas: el email debe contener '@' y la edad ser >= 18.
     * Devuelve las variables:
     *   - emailValido (boolean)
     *   - motivoRechazo (String, solo si es inválido)
     */
    @JobWorker(type = "registro.validar")
    public Map<String, Object> validar(@VariablesAsType Usuario usuario) {
        log.info("Validando usuario {}", usuario);
        // TODO implementar las reglas y devolver el Map con emailValido / motivoRechazo
        return Map.of("emailValido", true);
    }

    /**
     * TODO Parte B.2 — Crear la cuenta.
     * Genera un usuarioId con formato "U-" + UUID y devuélvelo como variable.
     * TODO Parte D — hazlo idempotente usando el email como clave natural.
     */
    @JobWorker(type = "registro.crear")
    public Map<String, Object> crearCuenta(@VariablesAsType Usuario usuario) {
        // TODO implementar
        return Map.of();
    }

    /**
     * TODO Parte B.3 — "Enviar" el email de bienvenida (solo log).
     * TODO Parte C — lanza RuntimeException si el email termina en "@falla.com".
     */
    @JobWorker(type = "registro.email")
    public void enviarEmail(@Variable String email, @Variable String usuarioId) {
        // TODO implementar
    }
}
