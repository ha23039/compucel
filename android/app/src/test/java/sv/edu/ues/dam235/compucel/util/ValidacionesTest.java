package sv.edu.ues.dam235.compucel.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ValidacionesTest {

    @Test
    public void correoSeNormaliza() {
        assertEquals("erick@ues.edu.sv", Validaciones.normalizarCorreo(" Erick@UES.edu.sv "));
        assertEquals("", Validaciones.normalizarCorreo(null));
    }

    @Test
    public void correos() {
        assertTrue(Validaciones.correoValido("erick@ues.edu.sv"));
        assertTrue(Validaciones.correoValido(" Erick@UES.edu.sv "));
        assertFalse(Validaciones.correoValido("erick@ues"));
        assertFalse(Validaciones.correoValido("erick.ues.edu.sv"));
        assertFalse(Validaciones.correoValido(""));
        assertFalse(Validaciones.correoValido(null));
    }

    @Test
    public void claves() {
        assertTrue(Validaciones.claveValida("abcd1234"));
        assertTrue(Validaciones.claveValida("Taller2026"));
        for (String c : new String[]{"abcdefgh", "12345678", "abc123!@", "abc1234", "", "abcd 1234"}) {
            assertFalse(c, Validaciones.claveValida(c));
        }
        assertFalse(Validaciones.claveValida(null));
    }

    @Test
    public void claveTieneLimiteDe72Caracteres() {
        String setentaYDos = "a1" + "b".repeat(70);
        assertTrue(Validaciones.claveValida(setentaYDos));
        assertFalse(Validaciones.claveValida(setentaYDos + "c"));
    }

    @Test
    public void nombres() {
        assertTrue(Validaciones.nombreValido("Erick H"));
        assertFalse(Validaciones.nombreValido("  Erick  "));
        assertFalse(Validaciones.nombreValido(null));
    }

    @Test
    public void telefonos() {
        assertTrue(Validaciones.telefonoValido("7654-3210"));
        assertFalse(Validaciones.telefonoValido("76543210"));
        assertFalse(Validaciones.telefonoValido("7654-321"));
        assertFalse(Validaciones.telefonoValido(null));
    }

    @Test
    public void duis() {
        assertTrue(Validaciones.duiValido("01234567-8"));
        assertFalse(Validaciones.duiValido("012345678"));
        assertFalse(Validaciones.duiValido("0123456-78"));
        assertFalse(Validaciones.duiValido("01234567-88"));
        assertFalse(Validaciones.duiValido("0123456a-8"));
        assertFalse(Validaciones.duiValido(null));
    }

    @Test
    public void nombresDePersonaSoloLlevanLetrasYEspacios() {
        assertTrue(Validaciones.soloLetrasYEspacios("Erick Enrique"));
        assertTrue(Validaciones.soloLetrasYEspacios("María José"));
        assertTrue(Validaciones.soloLetrasYEspacios("Núñez"));
        assertFalse(Validaciones.soloLetrasYEspacios("Juan@@#"));
        assertFalse(Validaciones.soloLetrasYEspacios("Ana_Lopez"));
        assertFalse(Validaciones.soloLetrasYEspacios("Pedro123"));
        assertFalse(Validaciones.soloLetrasYEspacios("O'Brien"));
        assertFalse(Validaciones.soloLetrasYEspacios("   "));
        assertFalse(Validaciones.soloLetrasYEspacios(""));
        assertFalse(Validaciones.soloLetrasYEspacios(null));
    }

    @Test
    public void nombreDeNegocioLlevaLetrasNumerosYEspacios() {
        assertTrue(Validaciones.soloLetrasNumerosYEspacios("Taller Santa Ana"));
        assertTrue(Validaciones.soloLetrasNumerosYEspacios("Celulares 24 Horas"));
        assertFalse(Validaciones.soloLetrasNumerosYEspacios("Taller <script>"));
        assertFalse(Validaciones.soloLetrasNumerosYEspacios("Cell & Co"));
        assertFalse(Validaciones.soloLetrasNumerosYEspacios("Taller\ud83d\ude00"));
        assertFalse(Validaciones.soloLetrasNumerosYEspacios(" "));
        assertFalse(Validaciones.soloLetrasNumerosYEspacios(null));
    }
}
