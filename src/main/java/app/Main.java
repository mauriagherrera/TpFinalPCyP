package app;

import motor.ViolacionInvarianteException;
import simulacion.ConfigurationLoader;
import simulacion.Ejecucion;
import simulacion.EventLog;

import java.nio.file.Path;
import java.util.Properties;

/**
 * Punto de entrada: una ejecucion de 200 invariantes con la configuracion de config/tp2.properties.
 * Para varias ejecuciones con cada politica, ver EjecucionesMultiples.
 * Codigo de salida: 0 si la ejecucion fue correcta, 1 si tuvo errores.
 */
public class Main {

    static final String CONFIGURACION = "config/tp2.properties";

    public static void main(String[] args) throws Exception {
        Properties config = new ConfigurationLoader().cargar(CONFIGURACION);
        Path directorio = Path.of(config.getProperty("salida.directorio"));

        System.out.println("Iniciando simulacion: politica=" + config.getProperty("politica")
                + ", invariantes=" + config.getProperty("simulacion.invariantes") + " ...");

        EventLog eventLog;
        try {
            eventLog = Ejecucion.ejecutar(config, directorio, "");
        } catch (ViolacionInvarianteException e) {
            System.out.println("NO SE PUDO INICIAR: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println("Termino en " + eventLog.getDuracionMs() + " ms. Politica: "
                + eventLog.getPolitica());
        System.out.println("Invariantes de transicion: " + eventLog.getConteos()
                + (eventLog.getSobrante().isEmpty() ? " -> log valido"
                : " -> ERROR, sobra: " + eventLog.getSobrante()));
        System.out.println("Invariantes de plaza: " + eventLog.getVerificaciones()
                + " verificaciones, " + eventLog.getViolaciones() + " violaciones");
        for (int t : eventLog.getConflicto()) {
            System.out.println("  Politica, T" + t + ": candidata " + eventLog.getVecesCandidata(t)
                    + " veces, elegida " + eventLog.getVecesElegida(t));
        }
        System.out.println("Resultados en: " + directorio.toAbsolutePath().normalize());

        if (eventLog.fueCortada()) {
            System.out.println("EJECUCION CORTADA: " + eventLog.getError());
        }
        System.out.println("Resultado: " + (eventLog.exitosa() ? "CORRECTA" : "CON ERRORES"));
        if (!eventLog.exitosa()) {
            System.exit(1);
        }
    }
}
