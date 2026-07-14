package com.bpmlab.viajes;

import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** "Base de datos" en memoria de reservas activas, consultable por REST para verificar las compensaciones. */
@Component
@RestController
public class RegistroReservas {

    private final ConcurrentHashMap<String, String> reservas = new ConcurrentHashMap<>();

    public void registrar(String reservaId, String descripcion) {
        reservas.put(reservaId, descripcion);
    }

    /** Idempotente: devuelve true si la reserva existía y fue eliminada. */
    public boolean cancelar(String reservaId) {
        return reservas.remove(reservaId) != null;
    }

    @GetMapping("/reservas")
    public Map<String, String> activas() {
        return Map.copyOf(reservas);
    }
}
