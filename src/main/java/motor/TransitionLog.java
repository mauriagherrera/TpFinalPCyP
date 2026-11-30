package motor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro de la ejecucion, lo escribe solo el monitor, con su mutex tomado, asi que no necesita
 * sincronizacion propia
 */
public class TransitionLog {

    private final long inicio = System.currentTimeMillis();
    private final StringBuilder secuencia = new StringBuilder();
    private final List<String> detalle = new ArrayList<String>();
    private final List<String> decisiones = new ArrayList<String>();
    private int decisionesConEleccion = 0; // habia mas de una despertable: la politica eligio
    private int[] vecesCandidata = new int[0]; // solo en decisiones con 2 o mas despertables
    private int[] vecesElegida = new int[0];

    void registrar(int transicion, String hilo, String marcado) {
        secuencia.append('T').append(transicion);
        detalle.add((System.currentTimeMillis() - inicio)
                + ";" + hilo
                + ";T" + transicion
                + ";" + marcado);
    }

    void registrarDecision(int disparada, boolean[] despertables, int elegida) {
        StringBuilder candidatas = new StringBuilder();
        int cantidad = 0;
        for (int t = 0; t < despertables.length; t++) {
            if (despertables[t]) {
                if (cantidad > 0) {
                    candidatas.append(' ');
                }
                candidatas.append('T').append(t);
                cantidad++;
            }
        }
        if (cantidad > 1) {
            decisionesConEleccion++;
            if (vecesCandidata.length != despertables.length) {
                vecesCandidata = new int[despertables.length];
                vecesElegida = new int[despertables.length];
            }
            for (int t = 0; t < despertables.length; t++) {
                if (despertables[t]) {
                    vecesCandidata[t]++;
                }
            }
            if (elegida >= 0 && elegida < vecesElegida.length) {
                vecesElegida[elegida]++;
            }
        }
        decisiones.add((System.currentTimeMillis() - inicio)
                + ";T" + disparada
                + ";" + candidatas
                + ";" + (elegida < 0 ? "ninguna" : "T" + elegida));
    }

    public String secuencia() {
        return secuencia.toString();
    }

    public int cantidadDecisiones() {
        return decisiones.size();
    }

    public int decisionesConEleccion() {
        return decisionesConEleccion;
    }

    public int[] vecesCandidata() {
        return vecesCandidata.clone();
    }

    public int[] vecesElegida() {
        return vecesElegida.clone();
    }

    public void guardarSecuencia(Path archivo) throws IOException {
        crearCarpeta(archivo);
        Files.write(archivo, secuencia.toString().getBytes(StandardCharsets.UTF_8));
    }

    public void guardarDetalle(Path archivo) throws IOException {
        guardar(archivo, "ms;hilo;transicion;marcado", detalle);
    }

    public void guardarDecisiones(Path archivo) throws IOException {
        guardar(archivo, "ms;disparada;despertables;elegida", decisiones);
    }

    private static void guardar(Path archivo, String encabezado, List<String> filas)
            throws IOException {
        crearCarpeta(archivo);
        List<String> lineas = new ArrayList<String>();
        lineas.add(encabezado);
        lineas.addAll(filas);
        Files.write(archivo, lineas, StandardCharsets.UTF_8);
    }

    private static void crearCarpeta(Path archivo) throws IOException {
        if (archivo.getParent() != null) {
            Files.createDirectories(archivo.getParent());
        }
    }
}
