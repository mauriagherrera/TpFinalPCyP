package test;

import org.junit.jupiter.api.Test;

import java.util.Random;

import politica.Politica;
import politica.PoliticaAleatoria;
import politica.PoliticaPriorizada;

/** Pruebas de las politicas: eligen SOLO entre las despertables y nunca "ninguna" si hay alguna. */
public class PoliticaTest {
    private static int pruebas = 0;

    private static final boolean[] CONFLICTO = despertables(10, 1, 4, 6, 9);
    private static final boolean[] SIN_T4 = despertables(10, 1, 6);
    private static final boolean[] NINGUNA = new boolean[10];

    public static void main(String[] args) {
        probarAleatoria();
        probarPriorizada();
        probarValidaciones();

        System.out.println("\n[OK] PoliticaTest: " + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static boolean[] despertables(int n, int... ts) {
        boolean[] v = new boolean[n];
        for (int t : ts) {
            v[t] = true;
        }
        return v;
    }

    private static void probarAleatoria() {
        System.out.println("\n=== Politica aleatoria ===");
        Politica p = new PoliticaAleatoria(new Random(7));
        int[] veces = new int[10];
        boolean siempreDespertable = true;
        for (int i = 0; i < 4000; i++) {
            int t = p.seleccionar(CONFLICTO);
            if (t < 0 || !CONFLICTO[t]) {
                siempreDespertable = false;
            } else {
                veces[t]++;
            }
        }
        comprobar(siempreDespertable, "siempre devuelve una despertable");
        comprobar(veces[1] > 850 && veces[4] > 850 && veces[6] > 850 && veces[9] > 850,
                "las cuatro despertables salen con frecuencia parecida " + java.util.Arrays.toString(veces));
        comprobar(p.seleccionar(NINGUNA) == Politica.NINGUNA, "sin despertables devuelve -1");
        comprobar(p.nombre().equals("aleatoria"), "nombre aleatoria");
    }

    private static void probarPriorizada() {
        System.out.println("\n=== Politica priorizada (T4) ===");
        Politica p = new PoliticaPriorizada(new int[]{4}, new Random(3));
        boolean siempreT4 = true;
        for (int i = 0; i < 200; i++) {
            siempreT4 &= p.seleccionar(CONFLICTO) == 4;
        }
        comprobar(siempreT4, "si T4 es despertable, se elige T4");

        boolean otraDespertable = true;
        boolean salioT1 = false;
        boolean salioT6 = false;
        for (int i = 0; i < 200; i++) {
            int t = p.seleccionar(SIN_T4);
            otraDespertable &= t == 1 || t == 6;
            salioT1 |= t == 1;
            salioT6 |= t == 6;
        }
        comprobar(otraDespertable && salioT1 && salioT6,
                "si T4 no es despertable, elige al azar entre las otras: nunca devuelve ninguna");
        comprobar(p.seleccionar(NINGUNA) == Politica.NINGUNA, "sin despertables devuelve -1");
        comprobar(p.nombre().equals("priorizada"), "nombre priorizada");
    }

    private static void probarValidaciones() {
        System.out.println("\n=== Validaciones ===");
        boolean sinAzar = false;
        try {
            new PoliticaAleatoria(null);
        } catch (IllegalArgumentException e) {
            sinAzar = true;
        }
        comprobar(sinAzar, "la aleatoria rechaza un generador null");

        boolean sinPrioridades = false;
        try {
            new PoliticaPriorizada(new int[0], new Random(1));
        } catch (IllegalArgumentException e) {
            sinPrioridades = true;
        }
        comprobar(sinPrioridades, "la priorizada rechaza una lista de prioridades vacia");
    }

    @Test
    void todasLasPruebas() {
        main(new String[0]);
    }
}
