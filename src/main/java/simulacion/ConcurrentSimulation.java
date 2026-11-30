package simulacion;

import motor.InvariantChecker;
import motor.LimiteDeDisparos;
import motor.Monitor;
import motor.PetriNet;
import motor.TimeController;
import motor.TransitionLog;
import politica.Politica;
import politica.PoliticaAleatoria;
import politica.PoliticaPriorizada;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;

/**
 * Arma el sistema (red, control de tiempo, politica, log, verificador, Monitor y los
 * 9 hilos), lo lanza, espera a que termine y devuelve los datos de la ejecucion
 */
public class ConcurrentSimulation {

    private static final int PLAZAS = 10;
    private static final int TRANSICIONES = 10;

    private static final int[][] ARCOS_PRE = {
            {0, 0}, {1, 1}, {7, 1}, {2, 2}, {3, 3}, {1, 4}, {7, 4}, {8, 4},
            {4, 5}, {1, 6}, {8, 6}, {5, 7}, {6, 8}, {9, 9}
    };
    private static final int[][] ARCOS_POST = {
            {1, 0}, {2, 1}, {3, 2}, {7, 3}, {9, 3}, {4, 4}, {7, 5}, {8, 5},
            {9, 5}, {5, 6}, {6, 7}, {8, 8}, {9, 8}, {0, 9}
    };
    private static final int[] MARCADO_INICIAL = {3, 0, 0, 0, 0, 0, 0, 1, 1, 0};

    private static final int[][] PESOS_INVARIANTES = {
            {0, 0, 1, 1, 1, 0, 0, 1, 0, 0},
            {0, 0, 0, 0, 1, 1, 1, 0, 1, 0},
            {1, 1, 1, 1, 1, 1, 1, 0, 0, 1}
    };
    private static final int[] CONSTANTES_INVARIANTES = {1, 1, 3};

    private static final int[] CONFLICTO_P1 = {1, 4, 6};

    private static final int[] PRIORIDADES = {4};

    private static final int[] TEMPORALES = {2, 3, 5, 7, 8};

    private static final int[][] SECUENCIAS = {
            {0}, {0}, {0}, {1, 2, 3}, {4, 5}, {6, 7, 8}, {9}, {9}, {9}
    };

    private static final int TRANSICION_INICIAL = 0;
    private static final int TRANSICION_FINAL = 9;

    // Seguro si algo se traba para no esperar para siempre
    private static final long ESPERA_MAXIMA_MS = 300000;

    private final Properties config;
    private TransitionLog registro;

    public ConcurrentSimulation(Properties config) {
        if (config == null) {
            throw new IllegalArgumentException("La configuracion no puede ser null");
        }
        this.config = config;
    }

    public static int[] conflicto() {
        return CONFLICTO_P1.clone();
    }

    public EventLog ejecutar() throws InterruptedException {
        long inicio = System.currentTimeMillis();

        int invariantes = Integer.parseInt(config.getProperty("simulacion.invariantes"));

        PetriNet red = crearRed();
        LimiteDeDisparos limite = crearLimite(invariantes);
        long[] alfas = crearTiempos();
        TimeController tiempo = new TimeController(alfas);
        Politica politica = crearPolitica();
        registro = new TransitionLog();
        InvariantChecker verificador = new InvariantChecker(red, PESOS_INVARIANTES, CONSTANTES_INVARIANTES);
        Monitor monitor = new Monitor(red, politica, registro, verificador, tiempo, limite);

        List<Thread> hilos = new ArrayList<Thread>();
        List<int[]> secuencias = new ArrayList<int[]>();
        List<TransitionWorker> workers = new ArrayList<TransitionWorker>();

        for (int i = 0; i < SECUENCIAS.length; i++) {
            int[] secuencia = SECUENCIAS[i];
            TransitionWorker worker = new TransitionWorker(monitor, secuencia);
            workers.add(worker);
            hilos.add(new Thread(worker, nombreDelHilo(i + 1, secuencia)));
            secuencias.add(secuencia);
        }

        for (Thread hilo : hilos) {
            hilo.start();
        }

        esperarA(hilos, System.currentTimeMillis() + ESPERA_MAXIMA_MS);

        long duracion = System.currentTimeMillis() - inicio;

        int hilosVivos = 0;
        for (Thread hilo : hilos) {
            if (hilo.isAlive()) {
                hilosVivos++;
            }
        }

        EventLog eventLog = new EventLog(secuencias, politica.nombre(), alfas, duracion,
                verificador.verificaciones(), verificador.violaciones());
        eventLog.registrarDecisiones(registro.cantidadDecisiones(), registro.decisionesConEleccion());
        eventLog.registrarEstadisticaPolitica(CONFLICTO_P1, registro.vecesCandidata(),
                registro.vecesElegida());
        eventLog.registrarHilosVivos(hilosVivos);

        for (TransitionWorker worker : workers) {
            if (worker.getCausaDelCorte() != null) {
                eventLog.registrarError(worker.getCausaDelCorte().getMessage());
                break;
            }
        }
        return eventLog;
    }

    public TransitionLog getTransitionLog() {
        return registro;
    }

    private void esperarA(List<Thread> hilos, long limite) throws InterruptedException {
        for (Thread hilo : hilos) {
            long restante = limite - System.currentTimeMillis();
            if (restante > 0) {
                hilo.join(restante);
            }

            if (hilo.isAlive()) {
                for (Thread otro : hilos) {
                    otro.interrupt();
                }
                throw new IllegalStateException(
                        "La simulacion no termino a tiempo: el hilo " + hilo.getName() + " sigue vivo");
            }
        }
    }

    private PetriNet crearRed() {
        int[][] pre = new int[PLAZAS][TRANSICIONES];
        int[][] post = new int[PLAZAS][TRANSICIONES];

        for (int[] arco : ARCOS_PRE) {
            pre[arco[0]][arco[1]] = 1;
        }
        for (int[] arco : ARCOS_POST) {
            post[arco[0]][arco[1]] = 1;
        }

        return new PetriNet(pre, post, MARCADO_INICIAL);
    }

    private LimiteDeDisparos crearLimite(int invariantes) {
        int[] limites = new int[TRANSICIONES];
        java.util.Arrays.fill(limites, LimiteDeDisparos.SIN_LIMITE);
        limites[TRANSICION_INICIAL] = invariantes;
        limites[TRANSICION_FINAL] = invariantes;
        return new LimiteDeDisparos(limites);
    }

    private Politica crearPolitica() {
        String semilla = config.getProperty("simulacion.semilla");
        Random azar = semilla == null ? new Random() : new Random(Long.parseLong(semilla));

        if ("aleatoria".equals(config.getProperty("politica"))) {
            return new PoliticaAleatoria(azar);
        }
        return new PoliticaPriorizada(PRIORIDADES, azar);
    }

    private long[] crearTiempos() {
        long[] alfas = new long[TRANSICIONES];
        for (int transicion : TEMPORALES) {
            alfas[transicion] = Long.parseLong(config.getProperty("tiempo.t" + transicion + ".ms"));
        }
        return alfas;
    }

    private String nombreDelHilo(int numero, int[] secuencia) {
        StringBuilder nombre = new StringBuilder("Hilo-").append(numero).append("(");
        for (int i = 0; i < secuencia.length; i++) {
            if (i > 0) {
                nombre.append('-');
            }
            nombre.append('T').append(secuencia[i]);
        }
        return nombre.append(')').toString();
    }
}
