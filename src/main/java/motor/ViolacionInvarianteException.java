package motor;

/**
 * Se lanza cuando, despues de un disparo, un invariante de plaza no da su constante.
 * Significa que la red o el monitor estan rotos por lo tanto la ejecucion se corta
 */
public class ViolacionInvarianteException extends IllegalStateException {

    public ViolacionInvarianteException(String mensaje) {
        super(mensaje);
    }
}
