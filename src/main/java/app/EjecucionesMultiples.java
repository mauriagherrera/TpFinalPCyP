package app;

import simulacion.ConcurrentSimulation;
import simulacion.ConfigurationLoader;
import simulacion.Ejecucion;
import simulacion.EventLog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Corre varias ejecuciones de 200 invariantes con cada politica y deja un resumen.
 * Codigo de salida: 0 si todas las corridas fueron correctas, 1 si alguna tuvo errores.
 */
public class EjecucionesMultiples {

    private static final String[] POLITICAS = {"aleatoria", "priorizada"};
    private static final int REPETICIONES_TIEMPOS = 2;
    private static final String[] TIEMPOS = {"tiempo.t2.ms", "tiempo.t3.ms", "tiempo.t5.ms",
            "tiempo.t7.ms", "tiempo.t8.ms"};
    private static final int[] CONFLICTO_P1 = ConcurrentSimulation.conflicto();

    public static void main(String[] args) throws IOException, InterruptedException {
        int cantidad = 5;
        boolean tiempos = false;
        for (String arg : args) {
            if (arg.equals("--tiempos")) {
                tiempos = true;
            } else {
                cantidad = Integer.parseInt(arg);
            }
        }

        Properties base = new ConfigurationLoader().cargar(Main.CONFIGURACION);
        Path carpeta = Path.of(base.getProperty("salida.directorio")).resolve("ejecuciones");

        Map<String, Map<String, String>> escenarios = new LinkedHashMap<String, Map<String, String>>();
        escenarios.put("A_base", new LinkedHashMap<String, String>());
        if (tiempos) {
            Map<String, String> alfa100 = new LinkedHashMap<String, String>();
            for (String clave : TIEMPOS) {
                alfa100.put(clave, "100");
            }
            escenarios.put("B_alfa100", alfa100);
            Map<String, String> tarjetaRapida = new LinkedHashMap<String, String>();
            tarjetaRapida.put("tiempo.t2.ms", "75");
            tarjetaRapida.put("tiempo.t3.ms", "75");
            escenarios.put("C_tarjeta_rapida", tarjetaRapida);
            Map<String, String> altoRiesgoLento = new LinkedHashMap<String, String>();
            altoRiesgoLento.put("tiempo.t5.ms", "300");
            escenarios.put("D_alto_riesgo_lento", altoRiesgoLento);
        }

        List<String> filas = new ArrayList<String>();
        filas.add(encabezado());
        List<String> promedios = new ArrayList<String>();
        promedios.add("escenario;politica;corridas;duracion_s;tarjeta;alto_riesgo;transferencia;"
                + "T4_candidata;T4_elegida;correctas");
        boolean todasCorrectas = true;

        for (Map.Entry<String, Map<String, String>> escenario : escenarios.entrySet()) {
            int repeticiones = escenario.getKey().equals("A_base") ? cantidad : REPETICIONES_TIEMPOS;
            for (String politica : POLITICAS) {
                double[] suma = new double[6];
                int correctas = 0;
                for (int i = 1; i <= repeticiones; i++) {
                    Properties config = new Properties();
                    config.putAll(base);
                    config.setProperty("politica", politica);
                    for (Map.Entry<String, String> cambio : escenario.getValue().entrySet()) {
                        config.setProperty(cambio.getKey(), cambio.getValue());
                    }
                    String etiqueta = escenario.getKey() + "_" + politica + "_" + i;
                    System.out.printf("Ejecucion %-32s ... ", etiqueta);
                    EventLog e = Ejecucion.ejecutar(config, carpeta, etiqueta);
                    System.out.printf("%6d ms, %3d / %3d / %3d, %s%n", e.getDuracionMs(),
                            conteo(e, "tarjeta"), conteo(e, "alto_riesgo"), conteo(e, "transferencia"),
                            e.exitosa() ? "CORRECTA" : "CON ERRORES");

                    filas.add(fila(escenario.getKey(), etiqueta, config, e));
                    suma[0] += e.getDuracionMs() / 1000.0;
                    suma[1] += conteo(e, "tarjeta");
                    suma[2] += conteo(e, "alto_riesgo");
                    suma[3] += conteo(e, "transferencia");
                    suma[4] += e.getVecesCandidata(4);
                    suma[5] += e.getVecesElegida(4);
                    if (e.exitosa()) {
                        correctas++;
                    } else {
                        todasCorrectas = false;
                    }
                }
                promedios.add(String.format(Locale.ROOT, "%s;%s;%d;%.2f;%.1f;%.1f;%.1f;%.1f;%.1f;%d",
                        escenario.getKey(), politica, repeticiones, suma[0] / repeticiones,
                        suma[1] / repeticiones, suma[2] / repeticiones, suma[3] / repeticiones,
                        suma[4] / repeticiones, suma[5] / repeticiones, correctas));
            }
        }

        Files.createDirectories(carpeta);
        Path resumen = carpeta.resolve("resumen_ejecuciones.csv");
        Path archivoPromedios = carpeta.resolve("promedios.csv");
        Files.write(resumen, filas, StandardCharsets.UTF_8);
        Files.write(archivoPromedios, promedios, StandardCharsets.UTF_8);

        System.out.println();
        promedios.forEach(System.out::println);
        System.out.println("\nResumen:   " + resumen.toAbsolutePath().normalize());
        System.out.println("Promedios: " + archivoPromedios.toAbsolutePath().normalize());
        System.out.println(todasCorrectas ? "Todas las ejecuciones fueron CORRECTAS"
                : "Hubo ejecuciones CON ERRORES");
        if (!todasCorrectas) {
            System.exit(1);
        }
    }

    private static int conteo(EventLog e, String clave) {
        Integer valor = e.getConteos().get(clave);
        return valor == null ? 0 : valor;
    }

    private static String encabezado() {
        StringBuilder sb = new StringBuilder("escenario;ejecucion;politica");
        for (String clave : TIEMPOS) {
            sb.append(';').append(clave.replace("tiempo.", "").replace(".ms", "_ms"));
        }
        sb.append(";duracion_ms;tarjeta;alto_riesgo;transferencia");
        for (int t : CONFLICTO_P1) {
            sb.append(";T").append(t).append("_candidata;T").append(t).append("_elegida");
        }
        return sb.append(";verificaciones_plaza;violaciones;sobrantes;hilos_vivos;regex;correcta")
                .toString();
    }

    private static String fila(String escenario, String etiqueta, Properties config, EventLog e) {
        StringBuilder sb = new StringBuilder();
        sb.append(escenario).append(';').append(etiqueta).append(';').append(config.getProperty("politica"));
        for (String clave : TIEMPOS) {
            sb.append(';').append(config.getProperty(clave));
        }
        sb.append(';').append(e.getDuracionMs())
                .append(';').append(conteo(e, "tarjeta"))
                .append(';').append(conteo(e, "alto_riesgo"))
                .append(';').append(conteo(e, "transferencia"));
        for (int t : CONFLICTO_P1) {
            sb.append(';').append(e.getVecesCandidata(t)).append(';').append(e.getVecesElegida(t));
        }
        return sb.append(';').append(e.getVerificaciones())
                .append(';').append(e.getViolaciones())
                .append(';').append(conteo(e, "sobrantes"))
                .append(';').append(e.getHilosVivos())
                .append(';').append(e.getSobrante().isEmpty() ? "OK" : "ERROR")
                .append(';').append(e.exitosa() ? "SI" : "NO")
                .toString();
    }
}
