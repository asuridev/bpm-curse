package com.bpmlab.testing;

import io.camunda.spring.client.exception.CamundaBpmnError;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests puros: sin Spring, sin Docker, sin motor. Los workers son métodos Java normales.
 */
class InventarioWorkersUnitTest {

    @Test
    void reservaDescuentaStock() {
        var workers = new InventarioWorkers();

        Map<String, Object> salida = workers.reservar("P1", "AAA", 2);

        assertEquals("RSV-P1", salida.get("reservaId"));
        assertEquals(3, workers.disponible("AAA"));
    }

    @Test
    void sinStockLanzaBpmnError() {
        var workers = new InventarioWorkers();

        CamundaBpmnError error = assertThrows(CamundaBpmnError.class,
                () -> workers.reservar("P2", "AAA", 99));

        assertEquals("SIN_STOCK", error.getErrorCode());
    }

    @Test
    void reservaRepetidaEsIdempotente() {
        var workers = new InventarioWorkers();

        workers.reservar("P3", "AAA", 2);
        Map<String, Object> segunda = workers.reservar("P3", "AAA", 2);

        assertEquals("RSV-P3", segunda.get("reservaId"));
        assertEquals(3, workers.disponible("AAA"));   // no descontó dos veces
    }
}
