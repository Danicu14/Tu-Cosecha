package com.danielcarpio.tucosecha.util;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class EstadoPedidoTest {

    @Test
    public void testEstadoConfirmado() {
        assertEquals("Tu cesta está confirmada", EstadoPedido.getMensajeEstado(EstadoPedido.CONFIRMADO));
    }

    @Test
    public void testEstadoPreparando() {
        assertEquals("Estamos preparando tu cesta", EstadoPedido.getMensajeEstado(EstadoPedido.PREPARANDO));
    }

    @Test
    public void testEstadoEnCamino() {
        assertEquals("¡Tu cesta está en camino!", EstadoPedido.getMensajeEstado(EstadoPedido.EN_CAMINO));
    }

    @Test
    public void testEstadoListoParaRecoger() {
        assertEquals("Tu cesta te espera en el huerto", EstadoPedido.getMensajeEstado(EstadoPedido.LISTO_PARA_RECOGER));
    }

    @Test
    public void testEstadoEntregado() {
        assertEquals("¡Cesta entregada! Que aproveche", EstadoPedido.getMensajeEstado(EstadoPedido.ENTREGADO));
    }

    @Test
    public void testEstadoCancelacionSolicitada() {
        assertEquals("Cancelación solicitada", EstadoPedido.getMensajeEstado(EstadoPedido.CANCELACION_SOLICITADA));
    }

    @Test
    public void testEstadoCancelado() {
        assertEquals("Pedido cancelado", EstadoPedido.getMensajeEstado(EstadoPedido.CANCELADO));
    }

    @Test
    public void testEstadoNull() {
        assertEquals("Tu cesta está confirmada", EstadoPedido.getMensajeEstado(null));
    }

    @Test
    public void testEstadoDesconocido() {
        assertEquals("Tu cesta está confirmada", EstadoPedido.getMensajeEstado("estado_inexistente"));
    }
}
