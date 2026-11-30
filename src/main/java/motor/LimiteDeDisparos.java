package motor;

/**
 * Cuantas veces puede dispararse cada transicion en esta ejecucion.
 */
public final class LimiteDeDisparos {

    public static final int SIN_LIMITE = -1;

    private final int[] limite;
    private final int[] disparos;

    public LimiteDeDisparos(int[] limite) {
        if (limite == null || limite.length == 0) {
            throw new IllegalArgumentException("Debe haber un limite por transicion");
        }
        for (int t = 0; t < limite.length; t++) {
            if (limite[t] < 0 && limite[t] != SIN_LIMITE) {
                throw new IllegalArgumentException("Limite invalido en T" + t + ": " + limite[t]);
            }
        }
        this.limite = limite.clone();
        this.disparos = new int[limite.length];
    }

    public static LimiteDeDisparos sinLimite(int transiciones) {
        int[] limite = new int[transiciones];
        java.util.Arrays.fill(limite, SIN_LIMITE);
        return new LimiteDeDisparos(limite);
    }

    int cantidad() {
        return limite.length;
    }

    // La transicion ya llego a su limite, no se dispara mas
    boolean agotada(int t) {
        return limite[t] != SIN_LIMITE && disparos[t] >= limite[t];
    }

    // Todas las transiciones con limite lo alcanzaron. Si ninguna tiene limite, nunca termina
    boolean terminada() {
        boolean hayLimites = false;
        for (int t = 0; t < limite.length; t++) {
            if (limite[t] != SIN_LIMITE) {
                hayLimites = true;
                if (disparos[t] < limite[t]) {
                    return false;
                }
            }
        }
        return hayLimites;
    }

    // El Monitor lo llama justo despues de cada disparo
    void registrar(int t) {
        disparos[t]++;
    }

    // Disparos de cada transicion hasta ahora (copia). Para las pruebas y los resultados
    public int[] disparos() {
        return disparos.clone();
    }
}
