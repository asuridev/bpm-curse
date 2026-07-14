package com.bpmlab.viajes;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import io.camunda.spring.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ViajeWorkers {

    private static final Logger log = LoggerFactory.getLogger(ViajeWorkers.class);

    private final RegistroReservas registro;

    public ViajeWorkers(RegistroReservas registro) {
        this.registro = registro;
    }

    private Map<String, Object> reservar(String tipo, String prefijo, String palabraFallo,
                                         String variableSalida, String viajeId, String destino) {
        if (destino != null && destino.contains(palabraFallo)) {
            throw CamundaError.bpmnError("SIN_DISPONIBILIDAD",
                    "No hay " + tipo + " disponible para " + destino);
        }
        String reservaId = prefijo + viajeId;
        registro.registrar(reservaId, tipo + " para viaje " + viajeId);
        log.info("Reservado {}: {}", tipo, reservaId);
        return Map.of(variableSalida, reservaId);
    }

    private void cancelar(String tipo, String reservaId) {
        if (reservaId == null) {
            log.info("⟲ COMPENSANDO {}: no había reserva, nada que cancelar", tipo);
            return;
        }
        boolean existia = registro.cancelar(reservaId);
        log.info("⟲ COMPENSANDO {}: {} {}", tipo, reservaId, existia ? "cancelada" : "ya estaba cancelada (idempotente)");
    }

    @JobWorker(type = "viajes.reservar-vuelo")
    public Map<String, Object> reservarVuelo(@Variable String viajeId, @Variable String destino) {
        return reservar("vuelo", "VUE-", "sinvuelo", "reservaVueloId", viajeId, destino);
    }

    @JobWorker(type = "viajes.cancelar-vuelo")
    public void cancelarVuelo(@Variable String reservaVueloId) {
        cancelar("vuelo", reservaVueloId);
    }

    @JobWorker(type = "viajes.reservar-hotel")
    public Map<String, Object> reservarHotel(@Variable String viajeId, @Variable String destino) {
        return reservar("hotel", "HOT-", "sinhotel", "reservaHotelId", viajeId, destino);
    }

    @JobWorker(type = "viajes.cancelar-hotel")
    public void cancelarHotel(@Variable String reservaHotelId) {
        // Parte D: para simular fallo transitorio del handler, lanza RuntimeException
        // las 2 primeras veces (usa un AtomicInteger de clase) y observa los retries.
        cancelar("hotel", reservaHotelId);
    }

    @JobWorker(type = "viajes.reservar-auto")
    public Map<String, Object> reservarAuto(@Variable String viajeId, @Variable String destino) {
        return reservar("auto", "AUT-", "sinauto", "reservaAutoId", viajeId, destino);
    }

    @JobWorker(type = "viajes.cancelar-auto")
    public void cancelarAuto(@Variable String reservaAutoId) {
        cancelar("auto", reservaAutoId);
    }

    @JobWorker(type = "viajes.confirmar")
    public void confirmar(@Variable String viajeId, @Variable String destino) {
        log.info("✔ Viaje {} a {} confirmado: vuelo + hotel + auto reservados", viajeId, destino);
    }
}
