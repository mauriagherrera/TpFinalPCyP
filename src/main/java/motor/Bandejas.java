package motor;

import java.util.concurrent.Semaphore;

/**
 * Bandejas del Monitor: las colas de condicion, una por transicion.
 *
 * Cada bandeja es un Semaphore inicializado en 0 (con fairness: sale primero el que llego primero)
 * y un contador de hilos esperando. El semaforo se usa solo como cola de espera: nunca tiene
 * permisos guardados salvo el instante entre que un hilo lo libera y el despertado lo toma.
 *
 * Todos los metodos, salvo dormir y tomarAvisoPendiente, se llaman con el mutex del Monitor
 * tomado: por eso los contadores son int comunes y no hacen falta clases atomicas.
 */
final class Bandejas {

    private final Semaphore[] bandejas;
    private final int[] esperando;

    Bandejas(int transiciones) {
        bandejas = new Semaphore[transiciones];
        esperando = new int[transiciones];
        for (int t = 0; t < transiciones; t++) {
            bandejas[t] = new Semaphore(0, true);
        }
    }

    void anotar(int t) {
        esperando[t]++;
    }

    boolean dormir(int t) {
        try {
            bandejas[t].acquire();
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    boolean tomarAvisoPendiente(int t) {
        return bandejas[t].tryAcquire();
    }

    void retirar(int t) {
        if (esperando[t] <= 0) {
            throw new IllegalStateException("No hay hilos anotados en la bandeja de T" + t);
        }
        esperando[t]--;
    }

    boolean hayEsperando(int t) {
        return esperando[t] > 0;
    }

    void despertar(int t) {
        if (esperando[t] <= 0) {
            throw new IllegalStateException("No hay hilos esperando en la bandeja de T" + t);
        }
        esperando[t]--;
        bandejas[t].release();
    }

    int primeraConEsperando() {
        for (int t = 0; t < esperando.length; t++) {
            if (esperando[t] > 0) {
                return t;
            }
        }
        return -1;
    }

    int cantidad() {
        return esperando.length;
    }
}
