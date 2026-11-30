package simulacion;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Lee config/tp2.properties, valida los valores y usa valores por defecto avisando por consola
 *
 * Los valores por defecto son los valores finales del proyecto: asi el programa corre igual en
 * cualquier maquina o IDE aunque el archivo no se encuentre. Cada vez que usa un valor por defecto lo avisa por consola
 *
 * No comparte estado, s ejecuta antes de lanzar los hilos
 */
public class ConfigurationLoader {

    // Claves obligatorias con su valor por defecto (el valor final del proyecto)
    private static final String[][] POR_DEFECTO = {
            {"simulacion.invariantes", "200"},
            {"politica", "priorizada"},
            {"tiempo.t2.ms", "150"},
            {"tiempo.t3.ms", "150"},
            {"tiempo.t5.ms", "150"},
            {"tiempo.t7.ms", "150"},
            {"tiempo.t8.ms", "150"},
            {"salida.directorio", "resultados"}
    };

    private static final String SEMILLA = "simulacion.semilla"; // opcional

    public Properties cargar(String ruta) {
        Properties archivo = new Properties();
        boolean encontrado = false;

        Path path = Path.of(ruta);
        if (Files.isRegularFile(path)) {
            try (Reader lector = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                archivo.load(lector);
                encontrado = true;
            } catch (IOException e) {
                aviso("No se pudo leer " + path.toAbsolutePath() + " (" + e.getMessage() + ").");
            }
        } else {
            aviso("No se encontro " + path.toAbsolutePath()
                    + " (directorio de trabajo: " + System.getProperty("user.dir") + ").");
        }

        if (!encontrado) {
            aviso("Se usan los valores por defecto para toda la configuracion.");
        }

        Properties resultado = new Properties();

        for (String[] entrada : POR_DEFECTO) {
            String clave = entrada[0];
            String porDefecto = entrada[1];
            String valor = archivo.getProperty(clave);

            if (valor == null || valor.isBlank()) {
                if (encontrado) {
                    aviso("Falta la propiedad " + clave + ". Se usa el valor por defecto: " + porDefecto);
                }
                resultado.setProperty(clave, porDefecto);
            } else if (!esValido(clave, valor.trim())) {
                aviso("Valor invalido para " + clave + ": '" + valor.trim()
                        + "'. Se usa el valor por defecto: " + porDefecto);
                resultado.setProperty(clave, porDefecto);
            } else {
                resultado.setProperty(clave, valor.trim());
            }
        }

        //Semilla opcional
        String semilla = archivo.getProperty(SEMILLA);
        if (semilla != null && !semilla.isBlank()) {
            if (esLong(semilla.trim())) {
                resultado.setProperty(SEMILLA, semilla.trim());
            } else {
                aviso("Valor invalido para " + SEMILLA + ": '" + semilla.trim() + "'. Se ignora.");
            }
        }

        return resultado;
    }

    private boolean esValido(String clave, String valor) {
        switch (clave) {
            case "simulacion.invariantes":
                return esLong(valor) && Long.parseLong(valor) >= 1 && Long.parseLong(valor) <= Integer.MAX_VALUE;
            case "politica":
                return valor.equals("aleatoria") || valor.equals("priorizada");
            case "salida.directorio":
                return !valor.isBlank();
            default: // tiempo.tN.ms
                return esLong(valor) && Long.parseLong(valor) >= 0;
        }
    }

    private boolean esLong(String valor) {
        try {
            Long.parseLong(valor);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void aviso(String mensaje) {
        System.err.println("[AVISO CONFIG] " + mensaje);
    }
}
