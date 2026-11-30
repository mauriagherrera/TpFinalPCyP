package motor;

import politica.Politica;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Monitor de concurrencia que guia la ejecucion de la red de Petri temporal
 *
 * Disciplina de señalizacion: Signal and Exit. El hilo que disparo y despierta a otro sale del
 * monitor sin soltar el mutex: el mutex pasa al despertado, que continua directamente (no vuelve
 * a pedirlo). Si no hay a quien despertar, recien ahi se libera el mutex
 *
 * Es agnostico a la red no nombra ninguna transicion ,lo que sabe le llega como dato, la red
 * en PetriNet (matrices y marcado), los tiempos en TimeController y cuantas veces puede dispararse
 * cada transicion en esta ejecucion en LimiteDeDisparos
 */
public class Monitor implements MonitorInterface {

    private final PetriNet red;
    private final Politica politica;
    private final TransitionLog registro;
    private final InvariantChecker verificador;
    private final TimeController tiempo;
    private final LimiteDeDisparos limite;
    private final Semaphore mutex = new Semaphore(1, true);
    private final Bandejas bandejas;
    private boolean cortada;

    public Monitor(PetriNet red, Politica politica, TransitionLog registro,
                   InvariantChecker verificador, TimeController tiempo, LimiteDeDisparos limite) {
        if (red == null || politica == null || registro == null || tiempo == null || limite == null) {
            throw new IllegalArgumentException("La red, la politica, el registro, el control de "
                    + "tiempo y el limite de disparos no pueden ser null");
        }
        if (tiempo.cantidad() != red.cantidadTransiciones()) {
            throw new IllegalArgumentException("Debe haber un tiempo por transicion");
        }
        if (limite.cantidad() != red.cantidadTransiciones()) {
            throw new IllegalArgumentException("Debe haber un limite de disparos por transicion");
        }

        red.registrarMonitor();

        this.red = red;
        this.politica = politica;
        this.registro = registro;
        this.verificador = verificador;
        this.tiempo = tiempo;
        this.limite = limite;
        this.bandejas = new Bandejas(red.cantidadTransiciones());

        tiempo.actualizarTimestamps(new boolean[red.cantidadTransiciones()],
                red.getSensibilizadas(), -1);
    }

    @Override
    public boolean fireTransition(int transition) {
        Thread hilo = Thread.currentThread();

        mutex.acquireUninterruptibly();

        while (true) {
            if (limite.terminada() || cortada || limite.agotada(transition)) {
                salirSinDisparar();
                return false;
            }

            if (hilo.isInterrupted()) {
                cortar("se interrumpio al hilo " + hilo.getName());
                return false;
            }

            if (!red.estaSensibilizada(transition)
                    || tiempo.hayOtroEsperandoVentana(transition, hilo)) {
                dormirEnBandeja(transition);
                continue;
            }

            switch (tiempo.evaluarVentana(transition)) {
                case ANTES_DE_VENTANA:
                    esperarVentana(transition, hilo);
                    continue;

                case DESPUES_DE_VENTANA:         // No ocurre dado que beta es infinito
                    salirSinDisparar();
                    return false;

                default:                         // NO_TEMPORAL o DENTRO_DE_VENTANA
                    disparar(transition, hilo);
                    senalizarSiguiente(transition);
                    return true;
            }
        }
    }

    private void dormirEnBandeja(int t) {
        bandejas.anotar(t);
        mutex.release();
        if (bandejas.dormir(t)) {
            return;
        }
        while (true) {
            if (bandejas.tomarAvisoPendiente(t)) {
                break;
            }
            if (tomarMutexLibre()) {
                bandejas.retirar(t);
                break;
            }
        }
        Thread.currentThread().interrupt();
    }

    private boolean tomarMutexLibre() {
        try {
            return mutex.tryAcquire(1, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            return false;
        }
    }

    private void disparar(int t, Thread hilo) {
        try {
            boolean[] antes = red.getSensibilizadas();
            red.disparar(t);
            limite.registrar(t);
            tiempo.actualizarTimestamps(antes, red.getSensibilizadas(), t);
            registro.registrar(t, hilo.getName(), java.util.Arrays.toString(red.getMarcado()));
            if (verificador != null) {
                verificador.verificar();
            }
        } catch (RuntimeException e) {
            cortar(e.getMessage());
            throw e;
        }
    }

    private void cortar(String motivo) {
        cortada = true;
        System.err.println("[EJECUCION CORTADA] " + motivo);
        pasarElMutexAlTerminar();
    }

    private void senalizarSiguiente(int disparada) {
        if (limite.terminada()) {
            pasarElMutexAlTerminar();
            return;
        }

        boolean[] despertables = calcularDespertables();
        int elegida = politica.seleccionar(despertables);
        registro.registrarDecision(disparada, despertables, elegida);

        if (elegida < 0) {
            if (hayAlguna(despertables)) {
                IllegalStateException e = new IllegalStateException(
                        "La politica no eligio ninguna transicion habiendo despertables");
                cortar(e.getMessage());
                throw e;
            }
            mutex.release();
            return;
        }

        if (elegida >= despertables.length || !despertables[elegida]) {
            IllegalStateException e = new IllegalStateException("La politica eligio T" + elegida
                    + ", que no es despertable");
            cortar(e.getMessage());
            throw e;
        }

        bandejas.despertar(elegida);
    }

    private boolean[] calcularDespertables() {
        boolean[] despertables = red.getSensibilizadas();
        for (int t = 0; t < despertables.length; t++) {
            despertables[t] = despertables[t]
                    && !limite.agotada(t)
                    && bandejas.hayEsperando(t)
                    && !tiempo.hayAlguienEsperandoVentana(t);
        }
        return despertables;
    }

    private void esperarVentana(int t, Thread hilo) {
        tiempo.marcarEsperandoVentana(t, hilo);
        long espera = tiempo.tiempoFaltante(t);
        mutex.release();
        try {
            Thread.sleep(espera);
        } catch (InterruptedException e) {
            hilo.interrupt();
        }
        mutex.acquireUninterruptibly();
        tiempo.limpiarEsperandoVentana(t, hilo);
    }

    private void salirSinDisparar() {
        if (limite.terminada() || cortada) {
            pasarElMutexAlTerminar();
        } else {
            mutex.release();
        }
    }

    /**
     * Fin de la ejecucion (normal, por error o por interrupcion), se despierta a un hilo de
     * cualquier bandeja pasandole el mutex, ese hilo ve la ejecucion terminada (o cortada) sale y
     * hace lo mismo con el siguiente, asi se vacian todas las bandejas en cadena, siempre con un
     * solo hilo dentro del monitor. El ultimo libera el mutex.
     */
    private void pasarElMutexAlTerminar() {
        int t = bandejas.primeraConEsperando();
        if (t >= 0) {
            bandejas.despertar(t);
        } else {
            mutex.release();
        }
    }

    private static boolean hayAlguna(boolean[] v) {
        for (boolean b : v) {
            if (b) {
                return true;
            }
        }
        return false;
    }
}
