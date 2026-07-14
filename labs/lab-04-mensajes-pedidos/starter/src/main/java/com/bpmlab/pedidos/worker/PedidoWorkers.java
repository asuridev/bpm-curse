package com.bpmlab.pedidos.worker;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PedidoWorkers {

    private static final Logger log = LoggerFactory.getLogger(PedidoWorkers.class);

    @JobWorker(type = "pedidos.preparar")
    public void preparar(@Variable String pedidoId) {
        log.info("Preparando pedido {} (reservando stock)", pedidoId);
    }

    @JobWorker(type = "pedidos.despachar")
    public void despachar(@Variable String pedidoId, @Variable Double montoPagado) {
        log.info("Despachando pedido {} — pago recibido: {}", pedidoId, montoPagado);
    }

    @JobWorker(type = "pedidos.cancelar")
    public void cancelar(@Variable String pedidoId) {
        log.info("Cancelando pedido {} (liberando stock)", pedidoId);
    }
}
