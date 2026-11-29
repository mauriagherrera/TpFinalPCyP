package test;

import org.junit.jupiter.api.Test;

import motor.InvariantChecker;
import motor.LimiteDeDisparos;
import motor.Monitor;
import motor.MonitorInterface;
import motor.PetriNet;
import motor.TimeController;
import motor.TransitionLog;
import politica.Politica;
import politica.PoliticaAleatoria;
import politica.PoliticaPriorizada;

import java.util.Arrays;
import java.util.Random;

/**
 * Pruebas de concurrencia del monitor (mutex con semaforo, Signal and Exit, politica despues del
 * disparo y semantica temporal), cada hilo escribe su propio casillero de
 * un arreglo y el hilo principal lo lee despues de join(), que garantiza la visibilidad
 */
public class MonitorTest {
    private static int pruebas = 0;
    private static final long LIMITE_MS = 10000;

    public static void main(String[] args) throws InterruptedException {
        probarUnicoMetodoPublico();
        probarExclusionMutua();
        probarEsperaYDespertar();
        probarPoliticaSoloDespuesDeDisparar();
        probarPoliticaNoPuedeDevolverNinguna();
        probarPriorizadaDespiertaT4();
        probarAleatoriaDespiertaATodas();
        probarFinDespiertaATodos();
        probarViolacionCortaLaEjecucion();
        probarVentanaDesdeLaSensibilizacion();
        probarNadieSeCuelaEnLaVentana();
        probarInterrupcion();
        probarInterrupcionCortaLaEjecucion();
        probarInterrupcionEnLaVentana();
        probarInterrupcionEnPlenaEjecucion();
        System.out.println("\n[OK] MonitorTest: " + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static Thread lanzar(String nombre, Runnable tarea) {
        Thread hilo = new Thread(tarea, nombre);
        hilo.setDaemon(true); // si una prueba falla, no deja la JVM colgada
        hilo.start();
        return hilo;
    }

    private static void esperarBloqueado(Thread hilo) throws InterruptedException {
        long limite = System.currentTimeMillis() + LIMITE_MS;
        while (hilo.getState() != Thread.State.WAITING && System.currentTimeMillis() < limite) {
            Thread.sleep(5);
        }
        if (hilo.getState() != Thread.State.WAITING) {
            throw new AssertionError("El hilo " + hilo.getName() + " no llego a bloquearse");
        }
    }

    private static void esperarFin(Thread... hilos) throws InterruptedException {
        for (Thread hilo : hilos) {
            hilo.join(LIMITE_MS);
            if (hilo.isAlive()) {
                for (Thread h : hilos) {
                    h.interrupt();
                }
                throw new AssertionError("Quedo bloqueado el hilo " + hilo.getName());
            }
        }
    }

    private static final class PoliticaContadora implements Politica {
        private final Politica delegada;
        int llamadas = 0;          // solo se toca con el mutex del Monitor tomado
        boolean soloDespertables = true;

        PoliticaContadora(Politica delegada) {
            this.delegada = delegada;
        }

        @Override
        public int seleccionar(boolean[] despertables) {
            llamadas++;
            int t = delegada.seleccionar(despertables);
            if (t >= 0 && !despertables[t]) {
                soloDespertables = false;
            }
            return t;
        }

        @Override
        public String nombre() {
            return "contadora";
        }
    }


    private static void probarUnicoMetodoPublico() {
        System.out.println("\n=== El Monitor tiene un unico metodo publico: fireTransition ===");
        int publicos = 0;
        String nombre = "";
        for (java.lang.reflect.Method m : Monitor.class.getDeclaredMethods()) {
            if (java.lang.reflect.Modifier.isPublic(m.getModifiers())) {
                publicos++;
                nombre = m.getName();
            }
        }
        comprobar(publicos == 1 && nombre.equals("fireTransition"),
                "el unico metodo publico es fireTransition (" + publicos + " publico/s)");
        int constructores = Monitor.class.getConstructors().length;
        comprobar(constructores == 1, "el Monitor tiene un solo constructor (" + constructores + ")");
    }

    private static void probarExclusionMutua() throws InterruptedException {
        System.out.println("\n=== Exclusion mutua: 10 hilos, 100 disparos ===");
        final PetriNet red = new PetriNet(new int[][]{{1}, {0}}, new int[][]{{0}, {1}},
                new int[]{100, 0});
        final MonitorInterface monitor = TestConfig.crearMonitor(red);
        final int[] exitos = new int[10];
        Thread[] hilos = new Thread[10];
        for (int i = 0; i < hilos.length; i++) {
            final int yo = i;
            hilos[i] = lanzar("Exclusion-" + i, () -> {
                for (int j = 0; j < 10; j++) {
                    if (monitor.fireTransition(0)) {
                        exitos[yo]++;
                    }
                }
            });
        }
        esperarFin(hilos);
        comprobar(Arrays.stream(exitos).sum() == 100, "100 disparos exitosos");
        comprobar(Arrays.equals(red.getMarcado(), new int[]{0, 100}), "marcado [0, 100]: no se perdio ninguno");
    }

    private static void probarEsperaYDespertar() throws InterruptedException {
        System.out.println("\n=== Bandejas: espera y despertar (Signal and Exit) ===");
        final PetriNet red = new PetriNet(new int[][]{{1, 0}, {0, 1}, {0, 0}},
                new int[][]{{0, 0}, {1, 0}, {0, 1}}, new int[]{1, 0, 0});
        final TransitionLog log = new TransitionLog();
        final MonitorInterface monitor = TestConfig.crearMonitor(red, new PoliticaAleatoria(new Random(1)), log);
        final boolean[] resultado = new boolean[2];

        Thread a = lanzar("Espera-T1", () -> resultado[0] = monitor.fireTransition(1));
        esperarBloqueado(a);
        comprobar(red.getMarcado()[2] == 0, "A espera sin disparar");

        Thread b = lanzar("Habilita-T0", () -> resultado[1] = monitor.fireTransition(0));
        esperarFin(a, b);
        comprobar(resultado[0] && resultado[1], "ambos disparos se completaron");
        comprobar(Arrays.equals(red.getMarcado(), new int[]{0, 0, 1}), "marcado [0, 0, 1]");
        comprobar(log.secuencia().equals("T0T1"), "el despertado disparo justo despues: T0T1");
    }

    private static void probarPoliticaSoloDespuesDeDisparar() throws InterruptedException {
        System.out.println("\n=== La politica se consulta solo despues de cada disparo ===");
        final PetriNet red = TestConfig.crearRed();
        final PoliticaContadora politica = new PoliticaContadora(new PoliticaAleatoria(new Random(5)));
        final TransitionLog log = new TransitionLog();
        final Monitor monitor = TestConfig.crearMonitor(red, politica, log, TestConfig.limite(20));
        Thread[] hilos = lanzarLosNueveHilos(monitor);
        esperarFin(hilos);

        int disparos = log.secuencia().length() / 2;
        comprobar(politica.llamadas == disparos - 1 || politica.llamadas == disparos,
                "una consulta por disparo (" + politica.llamadas + " consultas, " + disparos + " disparos)");
        comprobar(politica.llamadas == log.cantidadDecisiones(), "cada consulta queda registrada");
        comprobar(politica.soloDespertables, "siempre se le pasan y elige despertables");
    }

    private static void probarPoliticaNoPuedeDevolverNinguna() throws InterruptedException {
        System.out.println("\n=== La politica no puede devolver ninguna habiendo despertables ===");
        final PetriNet red = new PetriNet(new int[][]{{1, 0}, {0, 1}, {0, 0}},
                new int[][]{{0, 0}, {1, 0}, {0, 1}}, new int[]{1, 0, 0});
        Politica mala = new Politica() {
            @Override
            public int seleccionar(boolean[] despertables) {
                return NINGUNA;
            }

            @Override
            public String nombre() {
                return "mala";
            }
        };
        final Monitor monitor = TestConfig.crearMonitor(red, mala, new TransitionLog());
        final boolean[] resultadoA = {true};
        Thread a = lanzar("Espera-T1", () -> resultadoA[0] = monitor.fireTransition(1));
        esperarBloqueado(a);

        RuntimeException recibida = null;
        try {
            monitor.fireTransition(0);
        } catch (RuntimeException e) {
            recibida = e;
        }
        esperarFin(a);
        comprobar(recibida instanceof IllegalStateException,
                "el Monitor rechaza una politica que no elige ninguna con T1 despertable: "
                        + "el hilo que disparo T0 recibe la excepcion");
        comprobar(!resultadoA[0], "se corta la ejecucion: el hilo dormido sale con false");
    }

    private static void probarPriorizadaDespiertaT4() throws InterruptedException {
        System.out.println("\n=== Priorizada: con T1, T4 y T6 esperando, despierta a T4 ===");
        final PetriNet red = TestConfig.crearRed();
        final TransitionLog log = new TransitionLog();
        final Monitor monitor = TestConfig.crearMonitor(red, new PoliticaPriorizada(new int[]{4}, new Random(1)), log);
        Thread[] conflicto = esperarEnElConflicto(monitor);

        comprobar(monitor.fireTransition(0), "T0 deja un token en P1");
        esperarBloqueado(conflicto[0]);
        esperarBloqueado(conflicto[2]);
        Thread.sleep(50);
        comprobar(log.secuencia().equals("T0T4"), "despues de T0 se desperto y disparo T4");
        comprobar(!conflicto[1].isAlive(), "el hilo de T4 termino");
        comprobar(conflicto[0].isAlive() && conflicto[2].isAlive(), "T1 y T6 siguen esperando");
        comprobar(log.vecesCandidata()[1] == 1 && log.vecesCandidata()[4] == 1
                        && log.vecesCandidata()[6] == 1 && log.vecesElegida()[4] == 1,
                "estadistica: T1, T4 y T6 candidatas una vez y T4 elegida una vez");
        for (Thread h : conflicto) {
            h.interrupt();
        }
    }

    private static void probarAleatoriaDespiertaATodas() throws InterruptedException {
        System.out.println("\n=== Aleatoria: cualquiera de las tres puede ganar el conflicto ===");
        boolean[] gano = new boolean[10];
        for (int semilla = 0; semilla < 30; semilla++) {
            final PetriNet red = TestConfig.crearRed();
            final TransitionLog log = new TransitionLog();
            final Monitor monitor = TestConfig.crearMonitor(red, new PoliticaAleatoria(new Random(semilla)), log);
            Thread[] conflicto = esperarEnElConflicto(monitor);
            monitor.fireTransition(0);
            long limite = System.currentTimeMillis() + LIMITE_MS;
            while (log.secuencia().length() < 4 && System.currentTimeMillis() < limite) {
                Thread.sleep(2);
            }
            gano[log.secuencia().charAt(3) - '0'] = true;
            for (Thread h : conflicto) {
                h.interrupt();
            }
        }
        comprobar(gano[1] && gano[4] && gano[6], "en 30 corridas ganaron T1, T4 y T6");
    }

    private static Thread[] esperarEnElConflicto(final Monitor monitor) throws InterruptedException {
        int[] ts = {1, 4, 6};
        Thread[] hilos = new Thread[3];
        for (int i = 0; i < 3; i++) {
            final int t = ts[i];
            hilos[i] = lanzar("Espera-T" + t, () -> monitor.fireTransition(t));
            esperarBloqueado(hilos[i]);
        }
        return hilos;
    }

    private static void probarFinDespiertaATodos() throws InterruptedException {
        System.out.println("\n=== Fin: el ultimo T9 despierta a todos en cadena ===");
        final PetriNet red = TestConfig.crearRed();
        final LimiteDeDisparos limite = TestConfig.limite(30);
        final InvariantChecker verificador = new InvariantChecker(red, TestConfig.PESOS,
                new int[]{1, 1, 3});
        final Monitor monitor = TestConfig.crearMonitor(red, new PoliticaAleatoria(new Random(9)),
                new TransitionLog(), verificador, limite);
        Thread[] hilos = lanzarLosNueveHilos(monitor);
        esperarFin(hilos);
        comprobar(true, "los 9 hilos terminaron solos (ninguno quedo dormido en una bandeja)");
        comprobar(limite.disparos()[9] == 30 && limite.disparos()[0] == 30, "30 T0 y 30 T9");
        comprobar(Arrays.equals(red.getMarcado(), new int[]{3, 0, 0, 0, 0, 0, 0, 1, 1, 0}),
                "la red vuelve al marcado inicial");
        comprobar(verificador.violaciones() == 0, "invariantes de plaza en cada disparo: 0 violaciones");
    }

    private static void probarViolacionCortaLaEjecucion() throws InterruptedException {
        System.out.println("\n=== Una violacion de invariante de plaza corta la ejecucion ===");
        final PetriNet red = TestConfig.crearRed();
        final LimiteDeDisparos limite = TestConfig.limite(200);
        final TransitionLog log = new TransitionLog();
        final InvariantChecker verificador = new InvariantChecker(red,
                new int[][]{TestConfig.PESOS[0], TestConfig.PESOS[1], {1, 0, 0, 0, 0, 0, 0, 0, 0, 0}},
                new int[]{1, 1, 3});
        final Monitor monitor = TestConfig.crearMonitor(red, new PoliticaAleatoria(new Random(4)),
                log, verificador, limite);
        long inicio = System.currentTimeMillis();
        RuntimeException[] errores = new RuntimeException[9];
        Thread[] hilos = lanzarLosNueveHilos(monitor, errores);
        esperarFin(hilos);
        long ms = System.currentTimeMillis() - inicio;
        int conError = 0;
        boolean esViolacion = false;
        for (RuntimeException e : errores) {
            if (e != null) {
                conError++;
                esViolacion = e instanceof motor.ViolacionInvarianteException;
            }
        }
        comprobar(conError == 1 && esViolacion,
                "solo el hilo que disparo recibe la ViolacionInvarianteException; los demas salen con false");
        comprobar(verificador.violaciones() == 1, "se corta en la primera violacion");
        comprobar(limite.disparos()[9] == 0, "no se completo ningun invariante: no siguio ejecutando");
        comprobar(log.secuencia().equals("T0"),
                "el disparo que rompio el invariante quedo en el log antes de la excepcion");
        comprobar(ms < 2000, "los 9 hilos terminaron enseguida (" + ms + " ms), sin esperar el seguro");
    }

    private static Thread[] lanzarLosNueveHilos(final Monitor monitor) {
        return lanzarLosNueveHilos(monitor, new RuntimeException[9]);
    }

    private static Thread[] lanzarLosNueveHilos(final Monitor monitor, final RuntimeException[] errores) {
        int[][] secuencias = {{0}, {0}, {0}, {1, 2, 3}, {4, 5}, {6, 7, 8}, {9}, {9}, {9}};
        Thread[] hilos = new Thread[secuencias.length];
        for (int i = 0; i < secuencias.length; i++) {
            final int[] secuencia = secuencias[i];
            final int indice = i;
            hilos[i] = lanzar("Hilo-" + (i + 1), () -> {
                try {
                    while (true) {
                        for (int t : secuencia) {
                            if (!monitor.fireTransition(t)) {
                                return;
                            }
                        }
                    }
                } catch (RuntimeException e) {
                    errores[indice] = e;
                }
            });
        }
        return hilos;
    }

    private static void probarVentanaDesdeLaSensibilizacion() throws InterruptedException {
        System.out.println("\n=== Temporal: alfa se cuenta desde que se sensibilizo ===");
        final PetriNet red = new PetriNet(new int[][]{{1, 0}, {0, 1}, {0, 0}},
                new int[][]{{0, 0}, {1, 0}, {0, 1}}, new int[]{2, 0, 0});
        final Monitor monitor = new Monitor(red, new PoliticaAleatoria(new Random(1)),
                new TransitionLog(), null,
                new TimeController(new long[]{0, 150}), LimiteDeDisparos.sinLimite(2));

        monitor.fireTransition(0);
        long t0 = System.nanoTime();
        monitor.fireTransition(1);
        long espera = (System.nanoTime() - t0) / 1_000_000;
        comprobar(espera >= 140, "pedida apenas sensibilizada, T1 espera ~alfa (" + espera + " ms)");

        monitor.fireTransition(0);
        Thread.sleep(100);
        t0 = System.nanoTime();
        monitor.fireTransition(1);
        espera = (System.nanoTime() - t0) / 1_000_000;
        comprobar(espera >= 35 && espera < 110,
                "pedida 100 ms despues, solo espera lo que falta (" + espera + " ms)");
    }

    private static void probarNadieSeCuelaEnLaVentana() throws InterruptedException {
        System.out.println("\n=== Temporal: mientras uno espera la ventana, otro no se cuela ===");
        final PetriNet red = new PetriNet(new int[][]{{1, 0}, {0, 1}, {0, 0}},
                new int[][]{{0, 0}, {1, 0}, {0, 1}}, new int[]{1, 0, 0});
        final TransitionLog log = new TransitionLog();
        final Monitor monitor = new Monitor(red, new PoliticaAleatoria(new Random(1)), log, null,
                new TimeController(new long[]{0, 200}), LimiteDeDisparos.sinLimite(2));
        final String[] quien = new String[2];

        monitor.fireTransition(0);
        Thread a = lanzar("Primero", () -> { if (monitor.fireTransition(1)) quien[0] = "Primero"; });
        Thread.sleep(50);                           // A ya esta durmiendo por la ventana
        Thread b = lanzar("Segundo", () -> { if (monitor.fireTransition(1)) quien[1] = "Segundo"; });
        esperarFin(a);
        Thread.sleep(50);
        comprobar("Primero".equals(quien[0]) && quien[1] == null,
                "disparo el que esperaba la ventana; el otro fue a la bandeja");
        comprobar(b.isAlive(), "el segundo sigue esperando (T1 ya no esta sensibilizada)");
        b.interrupt();
        esperarFin(b);
    }

    private static void probarInterrupcion() throws InterruptedException {
        System.out.println("\n=== Interrupcion de un hilo que espera ===");
        final PetriNet red = new PetriNet(new int[][]{{1}}, new int[][]{{0}}, new int[]{0});
        final MonitorInterface monitor = TestConfig.crearMonitor(red);
        final boolean[] resultado = {true};
        Thread hilo = lanzar("Interrumpido", () -> resultado[0] = monitor.fireTransition(0));
        esperarBloqueado(hilo);
        hilo.interrupt();
        esperarFin(hilo);
        comprobar(!resultado[0], "fireTransition devuelve false al interrumpirlo");
    }

    private static void probarInterrupcionCortaLaEjecucion() throws InterruptedException {
        System.out.println("\n=== Interrumpir a un hilo dormido corta la ejecucion para todos ===");
        final PetriNet red = new PetriNet(new int[][]{{1}}, new int[][]{{0}}, new int[]{0});
        final MonitorInterface monitor = TestConfig.crearMonitor(red);
        final boolean[] resultado = {true, true};
        Thread a = lanzar("Interrumpido", () -> resultado[0] = monitor.fireTransition(0));
        esperarBloqueado(a);
        Thread b = lanzar("Companero", () -> resultado[1] = monitor.fireTransition(0));
        esperarBloqueado(b);                         // A y B duermen en la misma bandeja
        a.interrupt();
        esperarFin(a, b);
        comprobar(!resultado[0] && !resultado[1],
                "el interrumpido y el que dormia en la misma bandeja salen con false");
        comprobar(!monitor.fireTransition(0), "la ejecucion quedo cortada: nadie mas dispara");
    }

    private static void probarInterrupcionEnLaVentana() throws InterruptedException {
        System.out.println("\n=== Interrumpir a un hilo que espera su ventana temporal ===");
        final PetriNet red = new PetriNet(new int[][]{{1, 0}, {0, 1}, {0, 0}},
                new int[][]{{0, 0}, {1, 0}, {0, 1}}, new int[]{1, 0, 0});
        final Monitor monitor = new Monitor(red, new PoliticaAleatoria(new Random(1)),
                new TransitionLog(), null, new TimeController(new long[]{0, 500}),
                LimiteDeDisparos.sinLimite(2));
        monitor.fireTransition(0);
        final boolean[] resultado = {true};
        Thread a = lanzar("EnLaVentana", () -> resultado[0] = monitor.fireTransition(1));
        Thread.sleep(50);
        long inicio = System.currentTimeMillis();
        a.interrupt();
        esperarFin(a);
        long ms = System.currentTimeMillis() - inicio;
        comprobar(!resultado[0] && ms < 300, "sale enseguida con false (" + ms + " ms)");
        long t0 = System.currentTimeMillis();
        boolean disparo = monitor.fireTransition(1);
        comprobar(!disparo && System.currentTimeMillis() - t0 < 100,
                "la ventana no quedo tomada y la ejecucion quedo cortada: nadie queda colgado");
    }

    private static void probarInterrupcionEnPlenaEjecucion() throws InterruptedException {
        System.out.println("\n=== Interrumpir a un hilo cualquiera en plena ejecucion (9 hilos) ===");
        int corridas = 30;
        for (int semilla = 1; semilla <= corridas; semilla++) {
            final PetriNet red = TestConfig.crearRed();
            final Monitor monitor = TestConfig.crearMonitor(red,
                    new PoliticaAleatoria(new Random(semilla)), new TransitionLog(),
                    TestConfig.limite(100000));
            Thread[] hilos = lanzarLosNueveHilos(monitor);
            Thread.sleep(semilla % 4);
            hilos[semilla % hilos.length].interrupt();
            esperarFin(hilos);
        }
        comprobar(true, "en " + corridas + " corridas, interrumpir a un hilo termina a los 9 hilos");
    }

    @Test
    void todasLasPruebas() throws InterruptedException {
        main(new String[0]);
    }
}
