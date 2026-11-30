package politica;

import java.util.Random;

/**
 * Despierta primero a las transiciones de la lista de prioridades, en ese orden, si estan entre
 * las despertables. Si ninguna lo esta, elige al azar entre las demas (nunca devuelve "ninguna/null"
 * si hay alguna despertable).
 *
 */
public final class PoliticaPriorizada implements Politica {

    private final int[] prioridades;
    private final Politica respaldo;

    public PoliticaPriorizada(int[] prioridades, Random azar) {
        if (prioridades == null || prioridades.length == 0) {
            throw new IllegalArgumentException("Debe haber al menos una transicion prioritaria");
        }
        this.prioridades = prioridades.clone();
        this.respaldo = new PoliticaAleatoria(azar);
    }

    @Override
    public int seleccionar(boolean[] despertables) {
        for (int t : prioridades) {
            if (t >= 0 && t < despertables.length && despertables[t]) {
                return t;
            }
        }
        return respaldo.seleccionar(despertables);
    }

    @Override
    public String nombre() {
        return "priorizada";
    }
}
