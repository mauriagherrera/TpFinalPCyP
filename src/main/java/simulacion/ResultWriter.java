package simulacion;

import motor.TransitionLog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Escribe los archivos de salida cuando terminan los hilos:
 *   - archivo de transiciones: la secuencia de transiciones disparadas (la analiza LogAnalyzer)
 *   - archivo de detalle: por cada disparo, ms desde el inicio, hilo, transicion y marcado
 *   - archivo de decisiones: por cada disparo, despertables y transicion elegida por la politica
 *   - archivo de resultados: los datos de la ejecucion (hilos, politica, tiempos, duracion,
 *     verificaciones y conteos por tipo de invariante)
 *
 */
public class ResultWriter {

    public void escribirTransiciones(TransitionLog log, Path archivoTransiciones,
                                     Path archivoDetalle, Path archivoDecisiones) throws IOException {
        if (log == null) {
            throw new IllegalArgumentException("El log no puede ser null");
        }
        log.guardarSecuencia(archivoTransiciones);
        log.guardarDetalle(archivoDetalle);
        log.guardarDecisiones(archivoDecisiones);
    }

    public void escribirResultados(EventLog eventLog, Path archivo) throws IOException {
        if (eventLog == null) {
            throw new IllegalArgumentException("El EventLog no puede ser null");
        }

        Map<String, Integer> conteos = eventLog.getConteos();
        int tarjeta = valor(conteos, "tarjeta");
        int altoRiesgo = valor(conteos, "alto_riesgo");
        int transferencia = valor(conteos, "transferencia");
        int sobrantes = valor(conteos, "sobrantes");
        int disparosT9 = valor(conteos, "disparos_t9");
        int completos = tarjeta + altoRiesgo + transferencia;

        long[] tiempos = eventLog.getTiempos();
        List<int[]> hilos = eventLog.getHilos();

        List<String> lineas = new ArrayList<String>();
        lineas.add("RESULTADOS DE LA EJECUCION");
        lineas.add("==========================");
        lineas.add("");
        lineas.add("Politica: " + eventLog.getPolitica());
        lineas.add("Duracion: " + eventLog.getDuracionMs() + " ms");
        if (eventLog.fueCortada()) {
            lineas.add("");
            lineas.add("*** EJECUCION CORTADA POR UN ERROR ***");
            lineas.add("  " + eventLog.getError());
            lineas.add("  Los conteos de abajo corresponden a lo que se llego a disparar.");
        }
        lineas.add("");

        lineas.add("Hilos: " + hilos.size());
        for (int i = 0; i < hilos.size(); i++) {
            lineas.add("  Hilo " + (i + 1) + ": " + secuenciaComoTexto(hilos.get(i)));
        }
        lineas.add("");

        lineas.add("Tiempos de las transiciones temporales (ms):");
        for (int transicion = 0; transicion < tiempos.length; transicion++) {
            if (tiempos[transicion] > 0) {
                lineas.add("  T" + transicion + " = " + tiempos[transicion]);
            }
        }
        lineas.add("");

        lineas.add("Invariantes de plaza (verificados luego de cada disparo):");
        lineas.add("  Verificaciones: " + eventLog.getVerificaciones());
        lineas.add("  Violaciones: " + eventLog.getViolaciones());
        lineas.add("  Resultado: " + (eventLog.getViolaciones() == 0 ? "CUMPLE" : "NO CUMPLE"));
        lineas.add("");

        lineas.add("Politica (se consulta solo despues de cada disparo):");
        lineas.add("  Decisiones: " + eventLog.getDecisiones());
        lineas.add("  Con mas de una despertable: " + eventLog.getDecisionesConEleccion());
        lineas.add("  En esas decisiones, transiciones del conflicto en P1:");
        for (int t : eventLog.getConflicto()) {
            int candidata = eventLog.getVecesCandidata(t);
            int elegida = eventLog.getVecesElegida(t);
            lineas.add(String.format(Locale.ROOT, "    T%d: candidata %4d veces, elegida %4d (%5.1f%%)",
                    t, candidata, elegida, candidata == 0 ? 0.0 : 100.0 * elegida / candidata));
        }
        lineas.add("");

        lineas.add("Invariantes de transicion (analisis del log con una expresion regular):");
        lineas.add("  Tarjeta:       " + tarjeta + porcentaje(tarjeta, completos));
        lineas.add("  Alto riesgo:   " + altoRiesgo + porcentaje(altoRiesgo, completos));
        lineas.add("  Transferencia: " + transferencia + porcentaje(transferencia, completos));
        lineas.add("  Completos:     " + completos);
        lineas.add("  Disparos de T9 en el log: " + disparosT9);
        lineas.add("  Transiciones sobrantes: " + sobrantes
                + (sobrantes == 0 ? "" : " -> " + eventLog.getSobrante()));
        boolean cumple = sobrantes == 0 && completos == disparosT9 && disparosT9 > 0;
        lineas.add("  Resultado: " + (cumple ? "CUMPLE" : "ERROR")
                + " (no sobra ninguna transicion y cada T9 cierra un invariante completo)");
        lineas.add("");

        lineas.add("Hilos vivos al terminar: " + eventLog.getHilosVivos());
        lineas.add("RESULTADO DE LA EJECUCION: " + (eventLog.exitosa() ? "CORRECTA" : "CON ERRORES"));

        Path padre = archivo.toAbsolutePath().getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }
        Files.write(archivo, lineas, StandardCharsets.UTF_8);
    }

    private int valor(Map<String, Integer> conteos, String clave) {
        Integer valor = conteos.get(clave);
        return valor == null ? 0 : valor;
    }

    private String porcentaje(int parte, int total) {
        if (total == 0) {
            return "";
        }
        return String.format(Locale.ROOT, " (%.1f%%)", 100.0 * parte / total);
    }

    private String secuenciaComoTexto(int[] secuencia) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < secuencia.length; i++) {
            if (i > 0) {
                texto.append(", ");
            }
            texto.append('T').append(secuencia[i]);
        }
        return texto.toString();
    }
}
