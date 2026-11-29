package test;

import org.junit.jupiter.api.Test;

import motor.InvariantChecker;
import motor.Monitor;
import motor.PetriNet;

/** Pruebas del verificador de invariantes de plaza. */
public class InvariantCheckerTest {
    private static int pruebas = 0;

    private static PetriNet cicloChico() {
        int[][] pre = {{1, 0}, {0, 1}};
        int[][] post = {{0, 1}, {1, 0}};
        return new PetriNet(pre, post, new int[]{1, 0});
    }

    public static void main(String[] args) {
        probarSinViolaciones();
        probarConViolacion();
        probarMarcadoInicial();
        probarValidaciones();

        System.out.println("\n[OK] InvariantCheckerTest: "
                + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static void probarSinViolaciones() {
        System.out.println("\n=== Disparos validos: el invariante se mantiene ===");
        PetriNet red = cicloChico();
        Monitor monitor = TestConfig.crearMonitor(red);
        InvariantChecker verificador = new InvariantChecker(red, new int[][]{{1, 1}}, new int[]{1});

        verificador.verificar();
        monitor.fireTransition(0);
        verificador.verificar();
        monitor.fireTransition(1);
        verificador.verificar();

        comprobar(verificador.verificaciones() == 3, "se cuentan 3 verificaciones");
        comprobar(verificador.violaciones() == 0, "no hay violaciones");
    }

    private static void probarConViolacion() {
        System.out.println("\n=== Una violacion durante la ejecucion se detecta ===");
        PetriNet red = cicloChico();
        InvariantChecker verificador = new InvariantChecker(red, new int[][]{{1, 0}}, new int[]{1});
        TestConfig.crearMonitor(red).fireTransition(0); // marcado [0, 1]: sin verificador en el monitor

        boolean lanzo = false;
        try {
            verificador.verificar();
        } catch (motor.ViolacionInvarianteException e) {
            lanzo = e.getMessage().contains("suma=0") && e.getMessage().contains("esperado=1");
        }

        comprobar(lanzo, "la violacion lanza ViolacionInvarianteException con el detalle");
        comprobar(verificador.verificaciones() == 1, "se cuenta la verificacion");
        comprobar(verificador.violaciones() == 1, "se cuenta la violacion");
    }

    private static void probarMarcadoInicial() {
        System.out.println("\n=== El marcado inicial se verifica al construir ===");
        boolean lanzo = false;
        try {
            new InvariantChecker(cicloChico(), new int[][]{{1, 1}}, new int[]{2});
        } catch (motor.ViolacionInvarianteException e) {
            lanzo = e.getMessage().startsWith("El marcado inicial no cumple");
        }
        comprobar(lanzo, "un marcado inicial que no cumple las constantes se rechaza al construir");

        InvariantChecker bien = new InvariantChecker(cicloChico(), new int[][]{{1, 1}}, new int[]{1});
        comprobar(bien.verificaciones() == 0, "verificar M0 no cuenta como verificacion de disparo");

        new InvariantChecker(TestConfig.crearRed(), TestConfig.PESOS, new int[]{1, 1, 3});
        comprobar(true, "la red del TP cumple las constantes {1, 1, 3} en M0");
    }

    private static void probarValidaciones() {
        System.out.println("\n=== Validaciones del constructor ===");
        boolean lanzo = false;
        try {
            new InvariantChecker(cicloChico(), new int[][]{{1, 1, 1}}, new int[]{1});
        } catch (IllegalArgumentException e) {
            lanzo = true;
        }
        comprobar(lanzo, "una fila con largo distinto a la cantidad de plazas se rechaza");
    }

    @Test
    void todasLasPruebas() {
        main(new String[0]);
    }
}
