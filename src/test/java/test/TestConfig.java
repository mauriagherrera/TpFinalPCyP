
package test;

import motor.InvariantChecker;
import motor.LimiteDeDisparos;
import motor.Monitor;
import motor.PetriNet;
import motor.TimeController;
import motor.TransitionLog;
import politica.Politica;
import politica.PoliticaAleatoria;

import java.util.Random;

/** La red del TP para las pruebas. */
public class TestConfig {

    public static final int[][] PESOS = {
            {0, 0, 1, 1, 1, 0, 0, 1, 0, 0},
            {0, 0, 0, 0, 1, 1, 1, 0, 1, 0},
            {1, 1, 1, 1, 1, 1, 1, 0, 0, 1}
    };

    public static PetriNet crearRed() {

        int[][] pre = new int[10][10];
        int[][] post = new int[10][10];

        pre[0][0] = 1;
        pre[1][1] = 1;
        pre[1][4] = 1;
        pre[1][6] = 1;
        pre[2][2] = 1;
        pre[3][3] = 1;
        pre[4][5] = 1;
        pre[5][7] = 1;
        pre[6][8] = 1;
        pre[7][1] = 1;
        pre[7][4] = 1;
        pre[8][4] = 1;
        pre[8][6] = 1;
        pre[9][9] = 1;

        post[0][9] = 1;
        post[1][0] = 1;
        post[2][1] = 1;
        post[3][2] = 1;
        post[4][4] = 1;
        post[5][6] = 1;
        post[6][7] = 1;
        post[7][3] = 1;
        post[7][5] = 1;
        post[8][5] = 1;
        post[8][8] = 1;
        post[9][3] = 1;
        post[9][5] = 1;
        post[9][8] = 1;

        int[] marcadoInicial = {
                3, 0, 0, 0, 0, 0, 0, 1, 1, 0
        };

        return new PetriNet(pre, post, marcadoInicial);
    }

    public static LimiteDeDisparos limite(int invariantes) {
        int[] limites = new int[10];
        java.util.Arrays.fill(limites, LimiteDeDisparos.SIN_LIMITE);
        limites[0] = invariantes;
        limites[9] = invariantes;
        return new LimiteDeDisparos(limites);
    }

    /**
     * Monitor para las pruebas, con el unico constructor del Monitor: sin tiempos (todas las
     * transiciones inmediatas, alfa = 0) y, si no se pasan, sin verificador de invariantes y sin
     * limite de disparos.
     */
    public static Monitor crearMonitor(PetriNet red, Politica politica, TransitionLog log,
                                       InvariantChecker verificador, LimiteDeDisparos limite) {
        return new Monitor(red, politica, log, verificador,
                new TimeController(new long[red.cantidadTransiciones()]), limite);
    }

    public static Monitor crearMonitor(PetriNet red, Politica politica, TransitionLog log,
                                       InvariantChecker verificador) {
        return crearMonitor(red, politica, log, verificador,
                LimiteDeDisparos.sinLimite(red.cantidadTransiciones()));
    }

    public static Monitor crearMonitor(PetriNet red, Politica politica, TransitionLog log,
                                       LimiteDeDisparos limite) {
        return crearMonitor(red, politica, log, null, limite);
    }

    public static Monitor crearMonitor(PetriNet red, Politica politica, TransitionLog log) {
        return crearMonitor(red, politica, log, (InvariantChecker) null);
    }

    public static Monitor crearMonitor(PetriNet red) {
        return crearMonitor(red, new PoliticaAleatoria(new Random(1)), new TransitionLog());
    }
}
