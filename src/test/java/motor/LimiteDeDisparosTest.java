package motor;

import org.junit.jupiter.api.Test;

/** Pruebas del limite de disparos de la simulacion (no es parte de la red). */
public class LimiteDeDisparosTest {
    private static int pruebas = 0;

    public static void main(String[] args) {
        probarSinLimite();
        probarConLimite();
        probarValidaciones();
        probarLaRedNoTieneLimite();
        System.out.println("\n[OK] LimiteDeDisparosTest: " + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static void probarSinLimite() {
        System.out.println("\n=== Sin limite ===");
        LimiteDeDisparos limite = LimiteDeDisparos.sinLimite(3);
        for (int i = 0; i < 1000; i++) {
            limite.registrar(0);
        }
        comprobar(!limite.agotada(0), "sin limite, una transicion nunca se agota");
        comprobar(!limite.terminada(), "sin limites, la ejecucion no termina sola");
        comprobar(limite.disparos()[0] == 1000, "cuenta los disparos");
    }

    private static void probarConLimite() {
        System.out.println("\n=== Limite en la entrada y en la salida ===");
        LimiteDeDisparos limite = new LimiteDeDisparos(
                new int[]{2, LimiteDeDisparos.SIN_LIMITE, 2});
        limite.registrar(0);
        comprobar(!limite.agotada(0), "T0 con 1 de 2 disparos no esta agotada");
        limite.registrar(0);
        comprobar(limite.agotada(0), "T0 con 2 de 2 disparos esta agotada");
        comprobar(!limite.terminada(), "no termina mientras T2 no llegue a su limite");
        limite.registrar(2);
        limite.registrar(2);
        comprobar(limite.terminada(), "termina cuando todas las que tienen limite lo alcanzaron");
        comprobar(!limite.agotada(1), "la que no tiene limite sigue disponible");

        int[] copia = limite.disparos();
        copia[0] = 99;
        comprobar(limite.disparos()[0] == 2, "disparos() devuelve una copia");
    }

    private static void probarValidaciones() {
        System.out.println("\n=== Validaciones ===");
        int rechazos = 0;
        int[][] invalidos = {null, {}, {-5}};
        for (int[] limite : invalidos) {
            try {
                new LimiteDeDisparos(limite);
            } catch (IllegalArgumentException esperado) {
                rechazos++;
            }
        }
        comprobar(rechazos == invalidos.length, "rechaza null, vacio y limites negativos");
    }

    private static void probarLaRedNoTieneLimite() {
        System.out.println("\n=== La red de Petri no tiene limite de disparos ===");
        PetriNet red = new PetriNet(new int[][]{{0}}, new int[][]{{0}}, new int[]{0}); // fuente
        for (int i = 0; i < 1000; i++) {
            red.disparar(0);
        }
        comprobar(red.estaSensibilizada(0), "una transicion fuente se puede disparar siempre");
    }

    @Test
    void todasLasPruebas() {
        main(new String[0]);
    }
}
