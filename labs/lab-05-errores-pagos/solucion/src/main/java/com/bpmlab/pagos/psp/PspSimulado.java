package com.bpmlab.pagos.psp;

import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * PSP (pasarela de pagos) simulado. Comportamiento según el último dígito de la tarjeta:
 *   0 -> rechazo de negocio ("fondos insuficientes")
 *   5 -> falla técnica transitoria (falla los 2 primeros intentos por pedido)
 *   9 -> falla técnica permanente (siempre lanza excepción)
 *   otro -> pago exitoso
 */
@Component
public class PspSimulado {

    public record ResultadoPago(boolean rechazado, String motivo, String transaccionId) {}

    public static class PspTransitorioException extends RuntimeException {
        public PspTransitorioException(String msg) { super(msg); }
    }

    private final ConcurrentHashMap<String, AtomicInteger> intentosPorPedido = new ConcurrentHashMap<>();

    public ResultadoPago capturar(String pedidoId, String tarjeta, Double total) {
        char ultimo = tarjeta.charAt(tarjeta.length() - 1);
        int intento = intentosPorPedido
                .computeIfAbsent(pedidoId, k -> new AtomicInteger())
                .incrementAndGet();

        switch (ultimo) {
            case '0':
                return new ResultadoPago(true, "Fondos insuficientes", null);
            case '5':
                if (intento <= 2) {
                    throw new PspTransitorioException("HTTP 503 del PSP (intento " + intento + ")");
                }
                break;
            case '9':
                throw new IllegalStateException("HTTP 500 permanente del PSP");
            default:
                break;
        }
        return new ResultadoPago(false, null, "TX-" + UUID.randomUUID());
    }
}
