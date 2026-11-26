package sv.edu.ues.dam235.compucel.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TextoTest {

    @Test
    public void inicialesDeDosPalabras() {
        assertEquals("MF", Texto.iniciales("María Elena Flores"));
        assertEquals("ME", Texto.iniciales("maría elena"));
        assertEquals("A", Texto.iniciales("  Ana  "));
        assertEquals("?", Texto.iniciales("   "));
        assertEquals("?", Texto.iniciales(null));
    }

    @Test
    public void inicialesUsanPrimeroYUltimoApellido() {
        assertEquals("JH", Texto.iniciales("José Roberto Portillo Hernández"));
    }

    @Test
    public void telefonoSeFormateaMientrasSeEscribe() {
        assertEquals("7654", Texto.formatoTelefono("7654"));
        assertEquals("7654-3", Texto.formatoTelefono("76543"));
        assertEquals("7654-3210", Texto.formatoTelefono("76543210"));
        assertEquals("7654-3210", Texto.formatoTelefono("7654-3210"));
        assertEquals("7654-3210", Texto.formatoTelefono("7654 32101"));
        assertEquals("", Texto.formatoTelefono(null));
    }

    @Test
    public void duiSeFormateaMientrasSeEscribe() {
        assertEquals("0123", Texto.formatoDui("0123"));
        assertEquals("01234567", Texto.formatoDui("01234567"));
        assertEquals("01234567-8", Texto.formatoDui("012345678"));
        assertEquals("01234567-8", Texto.formatoDui("01234567-8"));
        assertEquals("01234567-8", Texto.formatoDui("01234567-89"));
        assertEquals("", Texto.formatoDui(null));
    }

    @Test
    public void fechaYHoraEnFormatoDeLaApp() {
        java.util.TimeZone utc = java.util.TimeZone.getTimeZone("UTC");
        assertEquals("01/12/2026 09:05", Texto.fechaHora(1_796_115_900_000L, utc));
        assertEquals("01/12/2026 03:05", Texto.fechaHora(1_796_115_900_000L, java.util.TimeZone.getTimeZone("America/El_Salvador")));
    }
}
