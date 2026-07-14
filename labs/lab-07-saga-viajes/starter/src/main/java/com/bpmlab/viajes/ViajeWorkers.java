package com.bpmlab.viajes;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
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

    /**
     * TODO Parte B — reservar vuelo:
     *  - si destino contiene "sinvuelo" -> CamundaError.bpmnError("SIN_DISPONIBILIDAD", "No hay vuelos a " + destino)
     *  - si no -> registro.registrar(reservaId, ...) con reservaId = "VUE-" + viajeId
     *             y devolver Map.of("reservaVueloId", reservaId)
     */
    @JobWorker(type = "viajes.reservar-vuelo")
    public Map<String, Object> reservarVuelo(@Variable String viajeId, @Variable String destino) {
        // TODO implementar
        return Map.of();
    }

    /** TODO Parte B — cancelar vuelo (handler de compensación). Idempotente. Log bien visible. */
    @JobWorker(type = "viajes.cancelar-vuelo")
    public void cancelarVuelo(@Variable String reservaVueloId) {
        // TODO implementar
    }

    /** TODO Parte B — igual que el vuelo, con "sinhotel", "HOT-" y reservaHotelId. */
    @JobWorker(type = "viajes.reservar-hotel")
    public Map<String, Object> reservarHotel(@Variable String viajeId, @Variable String destino) {
        // TODO implementar
        return Map.of();
    }

    /** TODO Parte B + Parte D (fallo transitorio del handler). */
    @JobWorker(type = "viajes.cancelar-hotel")
    public void cancelarHotel(@Variable String reservaHotelId) {
        // TODO implementar
    }

    /** TODO Parte B — igual, con "sinauto", "AUT-" y reservaAutoId. */
    @JobWorker(type = "viajes.reservar-auto")
    public Map<String, Object> reservarAuto(@Variable String viajeId, @Variable String destino) {
        // TODO implementar
        return Map.of();
    }

    /** TODO Parte B — cancelar auto. */
    @JobWorker(type = "viajes.cancelar-auto")
    public void cancelarAuto(@Variable String reservaAutoId) {
        // TODO implementar
    }

    @JobWorker(type = "viajes.confirmar")
    public void confirmar(@Variable String viajeId, @Variable String destino) {
        log.info("✔ Viaje {} a {} confirmado: vuelo + hotel + auto reservados", viajeId, destino);
    }
}
