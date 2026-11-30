package politica;

import java.util.Random;

/**
 * Elige al azar, con igual probabilidad, una de las transiciones despertables.
 * En el conflicto de P1 (T1, T4, T6) no hay un flujo con mayor porcentaje para elegir, el reparto que se obtiene lo
 * determina la estructura de la red (los recursos P7 y P8), no la politica
 */
public final class PoliticaAleatoria implements Politica {

    private final Random azar;

    public PoliticaAleatoria(Random azar) {
        if (azar == null) {
            throw new IllegalArgumentException("El generador aleatorio no puede ser null");
        }
        this.azar = azar;
    }

    @Override
    public int seleccionar(boolean[] despertables) {
        int cantidad = 0;
        for (boolean d : despertables) {
            if (d) {
                cantidad++;
            }
        }
        if (cantidad == 0) {
            return NINGUNA;
        }

        int elegida = azar.nextInt(cantidad); // la k-esima despertable
        for (int t = 0; t < despertables.length; t++) {
            if (despertables[t]) {
                if (elegida == 0) {
                    return t;
                }
                elegida--;
            }
        }
        return NINGUNA; // no se llega nunca
    }

    @Override
    public String nombre() {
        return "aleatoria";
    }
}
