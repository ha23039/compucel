package sv.edu.ues.dam235.compucel.datos;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.platform.app.InstrumentationRegistry;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

/** Ayuda de las pruebas: lee el primer valor de un LiveData observandolo en el hilo principal. */
public final class Valores {

    private Valores() {
    }

    public static <T> T de(LiveData<T> datos) throws InterruptedException {
        AtomicReference<T> valor = new AtomicReference<>();
        CountDownLatch listo = new CountDownLatch(1);
        Observer<T> observador = v -> {
            valor.set(v);
            listo.countDown();
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> datos.observeForever(observador));
        try {
            assertTrue("el LiveData no emitio", listo.await(5, TimeUnit.SECONDS));
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> datos.removeObserver(observador));
        }
        return valor.get();
    }
}
