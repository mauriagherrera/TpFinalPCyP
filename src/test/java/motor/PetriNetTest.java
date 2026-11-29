package motor;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

/** Pruebas de la lógica de la RdP. No usa bibliotecas externas */
public class PetriNetTest {
    private static int pruebas = 0;

    public static void main(String[] args) {
        probarValidaciones();
        probarDisparosYCopias();
        probarOverflow();
        probarRedDelTP();
        System.out.println("\n[OK] PetriNetTest: " + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static void esperarArgumentoInvalido(String descripcion,
                                                 int[][] pre, int[][] post, int[] marcado) {
        try {
            new PetriNet(pre, post, marcado);
            throw new AssertionError("Se aceptaron datos invalidos: " + descripcion);
        } catch (IllegalArgumentException esperado) {
            comprobar(true, descripcion);
        }
    }

    private static void probarValidaciones() {
        System.out.println("\n=== Validaciones ===");
        esperarArgumentoInvalido("Pre null", null, new int[][]{{0}}, new int[]{1});
        esperarArgumentoInvalido("Post null", new int[][]{{1}}, null, new int[]{1});
        esperarArgumentoInvalido("Marcado null", new int[][]{{1}}, new int[][]{{0}}, null);
        esperarArgumentoInvalido("Sin plazas", new int[][]{}, new int[][]{}, new int[]{});
        esperarArgumentoInvalido("Sin transiciones", new int[][]{{}}, new int[][]{{}}, new int[]{1});
        esperarArgumentoInvalido("Dimensiones incompatibles",
                new int[][]{{1, 0}, {0, 1}}, new int[][]{{0}, {1}}, new int[]{1, 0});
        esperarArgumentoInvalido("Fila null", new int[][]{null}, new int[][]{{0}}, new int[]{1});
        esperarArgumentoInvalido("Filas irregulares",
                new int[][]{{1, 0}, {1}}, new int[][]{{0, 1}, {0, 1}}, new int[]{1, 1});
        esperarArgumentoInvalido("Pre negativo", new int[][]{{-1}}, new int[][]{{0}}, new int[]{1});
        esperarArgumentoInvalido("Post negativo", new int[][]{{0}}, new int[][]{{-1}}, new int[]{1});
        esperarArgumentoInvalido("Marcado negativo", new int[][]{{1}}, new int[][]{{0}}, new int[]{-1});

        PetriNet red = new PetriNet(new int[][]{{1}}, new int[][]{{0}}, new int[]{1});
        probarIndiceInvalido(red, -1);
        probarIndiceInvalido(red, 99);
    }

    private static void probarIndiceInvalido(PetriNet red, int indice) {
        try {
            red.estaSensibilizada(indice);
            throw new AssertionError("Indice aceptado: " + indice);
        } catch (IllegalArgumentException esperado) {
            comprobar(true, "Indice invalido " + indice);
        }
    }

    private static void probarDisparosYCopias() {
        System.out.println("\n=== Disparos y copias defensivas ===");
        int[][] pre = {{1}, {0}};
        int[][] post = {{0}, {1}};
        int[] inicial = {1, 0};
        PetriNet red = new PetriNet(pre, post, inicial);

        pre[0][0] = 99;
        post[1][0] = 99;
        inicial[0] = 99;
        comprobar(Arrays.equals(red.getMarcado(), new int[]{1, 0}), "Marcado inicial copiado");
        comprobar(red.estaSensibilizada(0), "Matriz Pre copiada");
        int[] copia = red.getMarcado();
        copia[0] = 500;
        comprobar(red.getMarcado()[0] == 1, "GetMarcado no expone arreglo interno");
        comprobar(red.disparar(0), "Primer disparo");
        comprobar(Arrays.equals(red.getMarcado(), new int[]{0, 1}), "Matriz Post copiada");
        comprobar(!red.disparar(0), "Disparo rechazado por falta de tokens");
        comprobar(Arrays.equals(red.getMarcado(), new int[]{0, 1}), "Rechazo no cambia marcado");

        PetriNet peso2 = new PetriNet(new int[][]{{2}, {0}},
                new int[][]{{0}, {1}}, new int[]{1, 0});
        comprobar(!peso2.disparar(0), "Arco de peso 2 exige dos tokens");
        PetriNet fuente = new PetriNet(new int[][]{{0}},
                new int[][]{{1}}, new int[]{0});
        comprobar(fuente.disparar(0) && fuente.getMarcado()[0] == 1,
                "Transicion fuente produce token");
    }

    private static void probarOverflow() {
        System.out.println("\n=== Overflow y atomicidad del marcado ===");
        PetriNet red = new PetriNet(
                new int[][]{{0}, {0}},
                new int[][]{{1}, {1}},
                new int[]{0, Integer.MAX_VALUE});
        try {
            red.disparar(0);
            throw new AssertionError("No se detecto overflow");
        } catch (ArithmeticException esperado) {
            comprobar(Arrays.equals(red.getMarcado(), new int[]{0, Integer.MAX_VALUE}),
                    "Overflow detectado sin actualizacion parcial");
        }
    }

    private static void probarRedDelTP() {
        System.out.println("\n=== Red real del TP ===");
        PetriNet red = crearRedTP();
        int[] inicial = {3, 0, 0, 0, 0, 0, 0, 1, 1, 0};
        for (int t = 0; t < 10; t++) {
            comprobar(red.estaSensibilizada(t) == (t == 0), "Sensibilizacion inicial T" + t);
        }
        ejecutarSecuencia(red, "Tarjeta", new int[]{0, 1, 2, 3, 9});
        ejecutarSecuencia(red, "Alto riesgo", new int[]{0, 4, 5, 9});
        ejecutarSecuencia(red, "Transferencia", new int[]{0, 6, 7, 8, 9});
        comprobar(Arrays.equals(red.getMarcado(), inicial), "Tres flujos vuelven al marcado inicial");

        dispararYVerificar(red, 0);
        dispararYVerificar(red, 1);
        dispararYVerificar(red, 0);
        comprobar(!red.estaSensibilizada(4), "T4 no habilitada con P7 ocupado");
        dispararYVerificar(red, 2);
        dispararYVerificar(red, 3);
        comprobar(red.estaSensibilizada(4), "T4 habilitada al recuperar P7");
        dispararYVerificar(red, 4);
        dispararYVerificar(red, 5);
        dispararYVerificar(red, 9);
        dispararYVerificar(red, 9);
        comprobar(Arrays.equals(red.getMarcado(), inicial), "Conflicto recupera marcado inicial");
    }

    private static void ejecutarSecuencia(PetriNet red, String nombre, int[] secuencia) {
        for (int transicion : secuencia) {
            dispararYVerificar(red, transicion);
        }
        System.out.println("Flujo " + nombre + " finalizado");
    }

    private static void dispararYVerificar(PetriNet red, int transicion) {
        comprobar(red.disparar(transicion), "Disparo T" + transicion);
        comprobar(invariantesValidos(red.getMarcado()), "Invariantes luego de T" + transicion);
    }

    private static boolean invariantesValidos(int[] m) {
        boolean gateway = (long) m[7] + m[2] + m[3] + m[4] == 1;
        boolean antifraude = (long) m[8] + m[4] + m[5] + m[6] == 1;
        long pagos = m[9];
        for (int i = 0; i <= 6; i++) {
            pagos += m[i];
        }
        return gateway && antifraude && pagos == 3;
    }

    private static PetriNet crearRedTP() {
        int[][] pre = new int[10][10];
        int[][] post = new int[10][10];
        pre[0][0] = 1;
        pre[1][1] = 1; pre[1][4] = 1; pre[1][6] = 1;
        pre[2][2] = 1; pre[3][3] = 1; pre[4][5] = 1;
        pre[5][7] = 1; pre[6][8] = 1;
        pre[7][1] = 1; pre[7][4] = 1;
        pre[8][4] = 1; pre[8][6] = 1;
        pre[9][9] = 1;
        post[0][9] = 1; post[1][0] = 1;
        post[2][1] = 1; post[3][2] = 1; post[4][4] = 1;
        post[5][6] = 1; post[6][7] = 1;
        post[7][3] = 1; post[7][5] = 1;
        post[8][5] = 1; post[8][8] = 1;
        post[9][3] = 1; post[9][5] = 1; post[9][8] = 1;
        return new PetriNet(pre, post, new int[]{3, 0, 0, 0, 0, 0, 0, 1, 1, 0});
    }

    @Test
    void todasLasPruebas() {
        main(new String[0]);
    }
}
