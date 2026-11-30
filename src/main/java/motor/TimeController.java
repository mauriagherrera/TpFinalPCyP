package motor;

/**
 * Semantica temporal de la red, cada transicion tiene un intervalo [alfa, beta] en milisegundos,
 * contado desde el instante en que quedo sensibilizada.
 *
 *   - alfa: tiempo minimo que la transicion tiene que estar sensibilizada antes de dispararse.
 *   - beta: tiempo maximo. En este TP beta es INFINITO: ninguna transicion tiene limite superior.
 *   - Transicion inmediata: alfa = 0 y beta = INFINITO (se dispara apenas esta sensibilizada).
 *
 */
public class TimeController {

    public static final long INFINITO = Long.MAX_VALUE;

    public enum Ventana {
        NO_TEMPORAL,
        ANTES_DE_VENTANA,
        DENTRO_DE_VENTANA,
        DESPUES_DE_VENTANA
    }

    private final long[] alfa;
    private final long[] beta;
    private final long[] timestampSensibilizado;
    private final Thread[] hiloEsperandoVentana;

    public TimeController(long[] alfas) {
        this(alfas, betasInfinitos(alfas));
    }

    public TimeController(long[] alfas, long[] betas) {
        if (alfas == null || alfas.length == 0 || betas == null || betas.length != alfas.length) {
            throw new IllegalArgumentException("Debe haber un alfa y un beta por transicion");
        }
        for (int t = 0; t < alfas.length; t++) {
            if (alfas[t] < 0 || betas[t] < alfas[t]) {
                throw new IllegalArgumentException("Intervalo invalido en T" + t
                        + ": debe ser 0 <= alfa <= beta");
            }
        }
        this.alfa = alfas.clone();
        this.beta = betas.clone();
        this.timestampSensibilizado = new long[alfas.length];
        this.hiloEsperandoVentana = new Thread[alfas.length];
    }

    private static long[] betasInfinitos(long[] alfas) {
        if (alfas == null) {
            return null;
        }
        long[] betas = new long[alfas.length];
        java.util.Arrays.fill(betas, INFINITO);
        return betas;
    }

    public int cantidad() {
        return alfa.length;
    }

    public long alfa(int t) {
        return alfa[t];
    }

    public boolean esTemporal(int t) {
        return alfa[t] > 0 || beta[t] != INFINITO;
    }

    public Ventana evaluarVentana(int t) {
        if (!esTemporal(t)) {
            return Ventana.NO_TEMPORAL;
        }
        long transcurrido = ahora() - timestampSensibilizado[t];
        if (transcurrido < alfa[t]) {
            return Ventana.ANTES_DE_VENTANA;
        }
        if (beta[t] != INFINITO && transcurrido > beta[t]) {
            return Ventana.DESPUES_DE_VENTANA;
        }
        return Ventana.DENTRO_DE_VENTANA;
    }

    public long tiempoFaltante(int t) {
        return Math.max(1, timestampSensibilizado[t] + alfa[t] - ahora());
    }

    public void actualizarTimestamps(boolean[] antes, boolean[] despues, int disparada) {
        long ahora = ahora();
        for (int t = 0; t < despues.length; t++) {
            if (despues[t] && (!antes[t] || t == disparada)) {
                timestampSensibilizado[t] = ahora;
            }
        }
    }

    public void marcarEsperandoVentana(int t, Thread hilo) {
        hiloEsperandoVentana[t] = hilo;
    }

    public void limpiarEsperandoVentana(int t, Thread hilo) {
        if (hiloEsperandoVentana[t] == hilo) {
            hiloEsperandoVentana[t] = null;
        }
    }

    public boolean hayOtroEsperandoVentana(int t, Thread hilo) {
        return hiloEsperandoVentana[t] != null && hiloEsperandoVentana[t] != hilo;
    }
    public boolean hayAlguienEsperandoVentana(int t) {
        return hiloEsperandoVentana[t] != null;
    }

    private static long ahora() {
        return System.nanoTime() / 1_000_000L;
    }
}
