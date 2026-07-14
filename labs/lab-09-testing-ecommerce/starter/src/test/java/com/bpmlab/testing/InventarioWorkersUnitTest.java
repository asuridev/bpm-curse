package com.bpmlab.testing;

import org.junit.jupiter.api.Test;

/**
 * Unit tests puros: sin Spring, sin Docker, sin motor. Los workers son métodos Java normales.
 */
class InventarioWorkersUnitTest {

    @Test
    void reservaDescuentaStock() {
        // TODO 5: new InventarioWorkers(); reservar("P1", "AAA", 2);
        //         asercionar Map devuelto {reservaId: "RSV-P1"} y disponible("AAA") == 3
    }

    @Test
    void sinStockLanzaBpmnError() {
        // TODO 6: reservar("P2", "AAA", 99) debe lanzar la excepción de CamundaError.bpmnError
        //         con error code "SIN_STOCK" (usa assertThrows y revisa la excepción)
    }
}
