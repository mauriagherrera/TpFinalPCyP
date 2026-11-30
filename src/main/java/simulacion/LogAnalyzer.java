package simulacion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Analiza el archivo de transiciones disparadas con una sola expresion regular
 *
 * Los invariantes de transicion de la red son:
 *   Tarjeta:       T0, T1, T2, T3, T9
 *   Alto riesgo:   T0, T4, T5, T9
 *   Transferencia: T0, T6, T7, T8, T9
 *
 * los tres caminos van en una sola expresion regular. Con una regex por invariante se corre el riesgo de asignarle a un
 * invariante transiciones (T0 o T9) que pertenecian a otro, porque los tres comparten T0 y T9.
 *
 * Como los hilos se intercalan, entre transicion y transicion aparecen disparos de otras
 * transacciones cada (.*?) los captura. Cada vez que se encuentra un invariante completo se lo
 * reemplaza por lo que habia entre medio (los grupos capturados), se repite hasta que no se encuentra ninguno.
 *
 */
public class LogAnalyzer {


    private static final Pattern INVARIANTES = Pattern.compile(
            "T0(.*?)(?:T1(.*?)T2(.*?)T3|T4(.*?)T5|T6(.*?)T7(.*?)T8)(.*?)T9");

    private static final int GRUPO_TARJETA = 2;
    private static final int GRUPO_ALTO_RIESGO = 4;
    private static final int GRUPO_TRANSFERENCIA = 5;

    private static final Pattern TRANSICION = Pattern.compile("T\\d+");

    private String sobrante = "";

    public Map<String, Integer> analizar(Path archivo) throws IOException {
        String secuencia = Files.readString(archivo, StandardCharsets.UTF_8).trim();
        return analizar(secuencia);
    }

    public Map<String, Integer> analizar(String secuencia) {
        String limpia = secuencia.replaceAll("\\s+", "");
        int disparosT9 = contar(limpia, "T9");
        int tarjeta = 0;
        int altoRiesgo = 0;
        int transferencia = 0;

        String resto = limpia;
        while (true) {
            Matcher matcher = INVARIANTES.matcher(resto);
            if (!matcher.find()) {
                break;
            }

            if (matcher.group(GRUPO_TARJETA) != null) {
                tarjeta++;
            } else if (matcher.group(GRUPO_ALTO_RIESGO) != null) {
                altoRiesgo++;
            } else if (matcher.group(GRUPO_TRANSFERENCIA) != null) {
                transferencia++;
            }

            StringBuilder sinInvariante = new StringBuilder();
            sinInvariante.append(resto, 0, matcher.start());
            for (int grupo = 1; grupo <= matcher.groupCount(); grupo++) {
                if (matcher.group(grupo) != null) {
                    sinInvariante.append(matcher.group(grupo));
                }
            }
            sinInvariante.append(resto.substring(matcher.end()));
            resto = sinInvariante.toString();
        }

        sobrante = resto;

        Map<String, Integer> conteos = new LinkedHashMap<String, Integer>();
        conteos.put("tarjeta", tarjeta);
        conteos.put("alto_riesgo", altoRiesgo);
        conteos.put("transferencia", transferencia);
        conteos.put("sobrantes", resto.isEmpty() ? 0 : Math.max(1, contarTransiciones(resto)));
        conteos.put("disparos_t9", disparosT9);
        return conteos;
    }

    public String getSobrante() {
        return sobrante;
    }

    public boolean esValido() {
        return sobrante.isEmpty();
    }

    private int contar(String texto, String buscado) {
        int cantidad = 0;
        int indice = texto.indexOf(buscado);
        while (indice >= 0) {
            cantidad++;
            indice = texto.indexOf(buscado, indice + buscado.length());
        }
        return cantidad;
    }

    private int contarTransiciones(String texto) {
        Matcher m = TRANSICION.matcher(texto);
        int cantidad = 0;
        while (m.find()) {
            cantidad++;
        }
        return cantidad;
    }


    public static void main(String[] args) throws IOException {
        Path archivo = Path.of(args.length > 0 ? args[0] : "resultados/transiciones.txt");
        LogAnalyzer analizador = new LogAnalyzer();
        Map<String, Integer> c = analizador.analizar(archivo);
        int completos = c.get("tarjeta") + c.get("alto_riesgo") + c.get("transferencia");

        System.out.println("Archivo: " + archivo.toAbsolutePath().normalize());
        System.out.println("  Tarjeta:       " + c.get("tarjeta"));
        System.out.println("  Alto riesgo:   " + c.get("alto_riesgo"));
        System.out.println("  Transferencia: " + c.get("transferencia"));
        System.out.println("  Completos:     " + completos);
        System.out.println("  Disparos de T9 en el log: " + c.get("disparos_t9"));
        if (analizador.esValido()) {
            System.out.println("OK: no sobro ninguna transicion, el log es valido.");
        } else {
            System.out.println("ERROR: el log no es valido, sobraron " + c.get("sobrantes")
                    + " transiciones: " + analizador.getSobrante());
        }
    }
}
