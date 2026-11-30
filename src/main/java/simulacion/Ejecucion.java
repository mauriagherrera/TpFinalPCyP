package simulacion;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/**
 * Una ejecucion completa - corre la simulacion, escribe los archivos de salida, analiza el log con la
 * expresion regular y escribe los resultados. La usa Main y EjecucionesMultiples
 *
 * No comparte estado, corre en el hilo principal.
 */
public final class Ejecucion {

    private Ejecucion() {
    }

    public static EventLog ejecutar(Properties config, Path directorio, String etiqueta)
            throws IOException, InterruptedException {
        ConcurrentSimulation simulacion = new ConcurrentSimulation(config);
        EventLog eventLog = simulacion.ejecutar();

        String sufijo = etiqueta == null || etiqueta.isEmpty() ? "" : "_" + etiqueta;
        Path archivoTransiciones = directorio.resolve("transiciones" + sufijo + ".txt");
        Path archivoDetalle = directorio.resolve("detalle" + sufijo + ".csv");
        Path archivoDecisiones = directorio.resolve("decisiones" + sufijo + ".csv");
        Path archivoResultados = directorio.resolve("resultados" + sufijo + ".txt");

        ResultWriter escritor = new ResultWriter();
        escritor.escribirTransiciones(simulacion.getTransitionLog(), archivoTransiciones,
                archivoDetalle, archivoDecisiones);
        LogAnalyzer analizador = new LogAnalyzer();
        Map<String, Integer> conteos = analizador.analizar(archivoTransiciones);
        eventLog.registrarConteos(conteos);
        eventLog.registrarSobrante(analizador.getSobrante());

        escritor.escribirResultados(eventLog, archivoResultados);
        return eventLog;
    }
}
