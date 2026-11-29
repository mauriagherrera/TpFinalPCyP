package test;

import org.junit.jupiter.api.Test;

import java.util.Map;

import simulacion.LogAnalyzer;

/** Pruebas del analisis del log de transiciones con expresiones regulares. */
public class LogAnalyzerTest {
    private static int pruebas = 0;

    public static void main(String[] args) {
        probarInvariantesSimples();
        probarIntercalados();
        probarIncompletos();
        probarCasoDelT0MasViejo();
        probarLogsRotos();

        System.out.println("\n[OK] LogAnalyzerTest: "
                + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static void comprobarConteos(Map<String, Integer> c, int tarjeta, int altoRiesgo,
                                         int transferencia, int sobrantes, int t9, String que) {
        comprobar(c.get("tarjeta") == tarjeta, que + ": tarjeta = " + tarjeta);
        comprobar(c.get("alto_riesgo") == altoRiesgo, que + ": alto riesgo = " + altoRiesgo);
        comprobar(c.get("transferencia") == transferencia, que + ": transferencia = " + transferencia);
        comprobar(c.get("sobrantes") == sobrantes, que + ": sobrantes = " + sobrantes);
        comprobar(c.get("disparos_t9") == t9, que + ": disparos de T9 = " + t9);
    }

    private static void probarInvariantesSimples() {
        System.out.println("\n=== Un invariante de cada tipo, uno atras del otro ===");
        String log = "T0T1T2T3T9" + "T0T4T5T9" + "T0T6T7T8T9";
        comprobarConteos(new LogAnalyzer().analizar(log), 1, 1, 1, 0, 3, "secuencial");
    }

    private static void probarIntercalados() {
        System.out.println("\n=== Invariantes intercalados ===");
        String log = "T0T0T1T6T2T7T3T8T9T9";
        comprobarConteos(new LogAnalyzer().analizar(log), 1, 0, 1, 0, 2, "intercalado");

        String log2 = "T0T0T4T5T4T9T5T9";
        comprobarConteos(new LogAnalyzer().analizar(log2), 0, 2, 0, 0, 2, "alto riesgo doble");
    }

    private static void probarIncompletos() {
        System.out.println("\n=== Transacciones que no llegaron a T9 ===");
        String log = "T0T0T0T1T2T3T9";
        comprobarConteos(new LogAnalyzer().analizar(log), 1, 0, 0, 2, 1, "incompletos");
    }

    private static void probarCasoDelT0MasViejo() {
        System.out.println("\n=== El invariante toma el T0 mas cercano, no el mas viejo ===");
        String log = "T0T4T5T9T0T1T2T3T9";
        comprobarConteos(new LogAnalyzer().analizar(log), 1, 1, 0, 0, 2, "T0 mas viejo");

        String log2 = "T0T0T4T1T5T2T3T9T9";
        comprobarConteos(new LogAnalyzer().analizar(log2), 1, 1, 0, 0, 2, "T0 mas viejo (2)");
    }

    private static void probarLogsRotos() {
        System.out.println("\n=== Romper el log: cualquier sobrante es ERROR ===");
        String valido = "T0T0T1T6T2T7T3T8T9T9";
        LogAnalyzer a = new LogAnalyzer();
        a.analizar(valido);
        comprobar(a.esValido() && a.getSobrante().isEmpty(), "el log original es valido");

        a.analizar(valido + "T3");
        comprobar(!a.esValido() && a.getSobrante().equals("T3"), "un T3 de mas al final se detecta");

        a.analizar(valido.substring(2));
        comprobar(!a.esValido(), "si falta el primer T0 se detecta");

        a.analizar(valido.replaceFirst("T2", "T7"));
        comprobar(!a.esValido(), "un T2 cambiado por T7 se detecta");

        a.analizar("T0T1T3T2T9");
        comprobar(!a.esValido(), "T2 y T3 en orden invertido se detecta");

        a.analizar(valido + "X");
        comprobar(!a.esValido(), "un caracter que no es una transicion se detecta");
    }

    @Test
    void todasLasPruebas() {
        main(new String[0]);
    }
}
