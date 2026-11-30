package motor;

/**
 * Red de Petri generica, matrices pre (I-) y post (I+) y marcado.
 *
 * No sabe del sistema de pagos ni de cuantas veces se va a disparar, la red no tiene limite de
 * disparos
 */
public class PetriNet {

    private final int[][] pre;
    private final int[][] post;
    private int[] marcado;
    private boolean monitorAsignado = false;

    public PetriNet(int[][] pre, int[][] post, int[] marcadoInicial) {

        validarDatos(pre, post, marcadoInicial);

        this.pre = copiarMatriz(pre);
        this.post = copiarMatriz(post);
        this.marcado = marcadoInicial.clone();
    }

    private void validarDatos(int[][] pre, int[][] post, int[] marcadoInicial) {

        if (pre == null || post == null || marcadoInicial == null) {
            throw new IllegalArgumentException("Los datos no pueden ser null");
        }

        if (marcadoInicial.length == 0) {
            throw new IllegalArgumentException("La red debe tener al menos una plaza");
        }

        if (pre.length != marcadoInicial.length ||
                post.length != marcadoInicial.length) {

            throw new IllegalArgumentException(
                    "Las matrices deben tener una fila por cada plaza");
        }

        if (pre[0] == null || pre[0].length == 0) {
            throw new IllegalArgumentException(
                    "La red debe tener al menos una transicion");
        }

        int cantidadTransiciones = pre[0].length;

        for (int i = 0; i < marcadoInicial.length; i++) {

            if (pre[i] == null || post[i] == null ||
                    pre[i].length != cantidadTransiciones ||
                    post[i].length != cantidadTransiciones) {

                throw new IllegalArgumentException(
                        "Las matrices tienen dimensiones incorrectas");
            }

            if (marcadoInicial[i] < 0) {
                throw new IllegalArgumentException(
                        "El marcado inicial no puede ser negativo");
            }

            for (int j = 0; j < cantidadTransiciones; j++) {

                if (pre[i][j] < 0 || post[i][j] < 0) {
                    throw new IllegalArgumentException(
                            "Los pesos de los arcos no pueden ser negativos");
                }
            }
        }
    }

    private int[][] copiarMatriz(int[][] matriz) {
        int[][] copia = new int[matriz.length][];

        for (int i = 0; i < matriz.length; i++) {
            copia[i] = matriz[i].clone();
        }

        return copia;
    }

    public boolean estaSensibilizada(int transicion) {

        validarTransicion(transicion);

        for (int plaza = 0; plaza < marcado.length; plaza++) {

            if (marcado[plaza] < pre[plaza][transicion]) {
                return false;
            }
        }

        return true;
    }

    public boolean[] getSensibilizadas() {
        boolean[] sensibilizadas = new boolean[cantidadTransiciones()];
        for (int t = 0; t < sensibilizadas.length; t++) {
            sensibilizadas[t] = estaSensibilizada(t);
        }
        return sensibilizadas;
    }

    boolean disparar(int transicion) {

        if (!estaSensibilizada(transicion)) {
            return false;
        }

        int[] nuevoMarcado = new int[marcado.length];

        for (int plaza = 0; plaza < marcado.length; plaza++) {

            long nuevoValor = (long) marcado[plaza]
                    - pre[plaza][transicion]
                    + post[plaza][transicion];

            if (nuevoValor < 0 || nuevoValor > Integer.MAX_VALUE) {
                throw new ArithmeticException(
                        "Desbordamiento de tokens en plaza P" + plaza);
            }

            nuevoMarcado[plaza] = (int) nuevoValor;
        }

        marcado = nuevoMarcado;

        return true;
    }

    public int[] getMarcado() {
        return marcado.clone();
    }

    public int cantidadTransiciones() {
        return pre[0].length;
    }

    private void validarTransicion(int transicion) {

        int cantidadTransiciones = pre[0].length;

        if (transicion < 0 || transicion >= cantidadTransiciones) {

            throw new IllegalArgumentException(
                    "La transicion " + transicion + " no existe");
        }
    }

    void registrarMonitor() {
        if (monitorAsignado) {
            throw new IllegalStateException(
                    "La red ya tiene un monitor asociado");
        }

        monitorAsignado = true;
    }
}