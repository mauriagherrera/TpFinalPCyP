package simulacion;

import motor.MonitorInterface;

/**
 * Hilo generico: ejecuta en bucle su secuencia de transiciones. No tiene ninguna transicion
 * escrita adentro: la secuencia le llega como dato desde ConcurrentSimulation.
 *
 * Si fireTransition lanza una excepcion el hilo guarda la causa y termina. El Monitor ya corto
 * la ejecucion y desperto a los demas, que salen con false. La causa se consulta despues del join
 *
 */
public class TransitionWorker implements Runnable {

    private final MonitorInterface monitor;
    private final int[] secuencia;
    private RuntimeException causaDelCorte;

    public TransitionWorker(MonitorInterface monitor, int[] secuencia) {
        if (monitor == null) {
            throw new IllegalArgumentException("El monitor no puede ser null");
        }
        if (secuencia == null || secuencia.length == 0) {
            throw new IllegalArgumentException("La secuencia no puede ser null ni vacia");
        }
        this.monitor = monitor;
        this.secuencia = secuencia.clone();
    }

    @Override
    public void run() {
        try {
            while (true) {
                for (int transicion : secuencia) {
                    if (!monitor.fireTransition(transicion)) {
                        return;
                    }
                }
            }
        } catch (RuntimeException e) {
            causaDelCorte = e;
        }
    }

    public RuntimeException getCausaDelCorte() {
        return causaDelCorte;
    }
}
