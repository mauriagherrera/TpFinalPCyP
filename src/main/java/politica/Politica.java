package politica;

/**
 * Politica del monitor: decide a que bandeja despertar despues de un disparo.
 *
 * El Monitor la consulta una sola vez por disparo, despues de disparar, con el vector de
 * transiciones despertables (sensibilizadas, con hilos en su bandeja y sin nadie esperando su
 * ventana de tiempo). No decide si una transicion se puede disparar, eso lo decide solo la red
 *
 * Contrato:
 *   - si hay al menos una despertable, devuelve el indice de una de ellas (nunca ninguna/null)
 *   - si no hay ninguna, devuelve -1 y el Monitor libera el mutex
 */
public interface Politica {

    int NINGUNA = -1;

    int seleccionar(boolean[] despertables);

    String nombre();
}
