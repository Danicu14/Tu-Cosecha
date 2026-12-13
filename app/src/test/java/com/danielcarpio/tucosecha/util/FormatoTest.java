package com.danielcarpio.tucosecha.util;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class FormatoTest {

    @Test
    public void testEnterosSinDecimales() {
        assertEquals("2 uds", Formato.cantidad(2.0, "ud"));
    }

    @Test
    public void testDecimalesConComa() {
        assertEquals("0,5 kg", Formato.cantidad(0.5, "kg"));
    }

    @Test
    public void testSingularConValor1() {
        assertEquals("1 ud", Formato.cantidad(1.0, "ud"));
        assertEquals("1 manojo", Formato.cantidad(1.0, "manojo"));
    }

    @Test
    public void testPluralConValorMayorQue1() {
        assertEquals("2 manojos", Formato.cantidad(2.0, "manojo"));
    }

    @Test
    public void testUnidadKgSinPlural() {
        assertEquals("1 kg", Formato.cantidad(1.0, "kg"));
        assertEquals("2 kg", Formato.cantidad(2.0, "kg"));
    }
}
