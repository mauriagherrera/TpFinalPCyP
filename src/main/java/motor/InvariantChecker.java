package motor;

/**
 * Verifica los invariantes de plaza de la red
 *
 * Verifica el marcado inicial: si no cumple, lanza ViolacionInvarianteException y la
 * simulacion ni siquiera arranca
 * Despues lo llama el Monitor justo despues de cada disparo, con su mutex tomado. Si un invariante
 * no se cumple, cuenta la violacion y lanza ViolacionInvarianteException, el Monitor corta la
 * ejecucion
 */
public class InvariantChecker {

    private final PetriNet red;
    private final int[][] pesos;
    private final int[] constantes;
    private int verificaciones = 0;
    private int violaciones = 0;

    public InvariantChecker(PetriNet red, int[][] pesos, int[] constantes) {
        if (red == null || pesos == null || constantes == null) {
            throw new IllegalArgumentException("La red, los pesos y las constantes no pueden ser null");
        }
        if (pesos.length != constantes.length) {
            throw new IllegalArgumentException("Debe haber una constante por cada fila de pesos");
        }

        int plazas = red.getMarcado().length;
        int[][] copia = new int[pesos.length][];
        for (int i = 0; i < pesos.length; i++) {
            if (pesos[i] == null || pesos[i].length != plazas) {
                throw new IllegalArgumentException(
                        "Cada fila de pesos debe tener un peso por plaza (" + plazas + ")");
            }
            copia[i] = pesos[i].clone();
        }

        this.red = red;
        this.pesos = copia;
        this.constantes = constantes.clone();

        String falla = incumplidos(red.getMarcado());
        if (!falla.isEmpty()) {
            throw new ViolacionInvarianteException("El marcado inicial no cumple los invariantes de plaza: "
                    + falla);
        }
    }

    public void verificar() {
        String falla = incumplidos(red.getMarcado());
        verificaciones++;
        if (!falla.isEmpty()) {
            violaciones++;
            System.err.println("[VIOLACION] " + falla);
            throw new ViolacionInvarianteException("Se violo un invariante de plaza en la verificacion "
                    + verificaciones + ": " + falla);
        }
    }

    private String incumplidos(int[] marcado) {
        StringBuilder detalle = new StringBuilder();
        for (int i = 0; i < pesos.length; i++) {
            long suma = 0;
            for (int plaza = 0; plaza < marcado.length; plaza++) {
                suma += (long) pesos[i][plaza] * marcado[plaza];
            }
            if (suma != constantes[i]) {
                detalle.append(detalle.length() == 0 ? "" : "; ")
                        .append("Invariante de plaza ").append(i)
                        .append(": suma=").append(suma)
                        .append(", esperado=").append(constantes[i])
                        .append(", marcado=").append(java.util.Arrays.toString(marcado));
            }
        }
        return detalle.toString();
    }

    public int verificaciones() {
        return verificaciones;
    }

    public int violaciones() {
        return violaciones;
    }
}
