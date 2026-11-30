package simulacion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos de una ejecucion: hilos, politica, tiempos, duracion, resultado de
 * las verificaciones de invariantes de plaza, cantidad de decisiones de la politica y, al final,
 * los conteos por tipo de invariante y lo que sobro del log.
 *
 * No se comparte entre hilos: lo crea ConcurrentSimulation cuando terminan los hilos y despues
 * lo completa Main con los conteos que calcula LogAnalyzer.
 */
public class EventLog {

    private final List<int[]> hilos;
    private final String politica;
    private final long[] tiempos;
    private final long duracionMs;
    private final int verificaciones;
    private final int violaciones;
    private Map<String, Integer> conteos = new LinkedHashMap<String, Integer>();
    private String sobrante = "";
    private int decisiones;
    private int decisionesConEleccion;
    private int hilosVivos;
    private int[] conflicto = new int[0];
    private int[] vecesCandidata = new int[0];
    private int[] vecesElegida = new int[0];
    private String error;

    public EventLog(List<int[]> hilos, String politica, long[] tiempos,
                    long duracionMs, int verificaciones, int violaciones) {
        if (hilos == null || politica == null || tiempos == null) {
            throw new IllegalArgumentException("Los hilos, la politica y los tiempos no pueden ser null");
        }

        List<int[]> copiaHilos = new ArrayList<int[]>();
        for (int[] secuencia : hilos) {
            copiaHilos.add(secuencia.clone());
        }

        this.hilos = copiaHilos;
        this.politica = politica;
        this.tiempos = tiempos.clone();
        this.duracionMs = duracionMs;
        this.verificaciones = verificaciones;
        this.violaciones = violaciones;
    }

    public void registrarConteos(Map<String, Integer> conteos) {
        if (conteos == null) {
            throw new IllegalArgumentException("Los conteos no pueden ser null");
        }
        this.conteos = new LinkedHashMap<String, Integer>(conteos);
    }

    public void registrarSobrante(String sobrante) {
        this.sobrante = sobrante == null ? "" : sobrante;
    }

    public void registrarDecisiones(int decisiones, int conEleccion) {
        this.decisiones = decisiones;
        this.decisionesConEleccion = conEleccion;
    }

    public void registrarEstadisticaPolitica(int[] conflicto, int[] vecesCandidata, int[] vecesElegida) {
        this.conflicto = conflicto.clone();
        this.vecesCandidata = vecesCandidata.clone();
        this.vecesElegida = vecesElegida.clone();
    }

    public int[] getConflicto() {
        return conflicto.clone();
    }

    public int getVecesCandidata(int t) {
        return t < vecesCandidata.length ? vecesCandidata[t] : 0;
    }

    public int getVecesElegida(int t) {
        return t < vecesElegida.length ? vecesElegida[t] : 0;
    }

    public void registrarHilosVivos(int hilosVivos) {
        this.hilosVivos = hilosVivos;
    }

    public void registrarError(String error) {
        this.error = error;
    }

    public int getHilosVivos() {
        return hilosVivos;
    }

    public String getError() {
        return error;
    }

    public boolean fueCortada() {
        return error != null;
    }

    public boolean exitosa() {
        Integer sobrantes = conteos.get("sobrantes");
        return error == null && hilosVivos == 0 && violaciones == 0
                && sobrantes != null && sobrantes == 0;
    }

    public String getSobrante() {
        return sobrante;
    }

    public int getDecisiones() {
        return decisiones;
    }

    public int getDecisionesConEleccion() {
        return decisionesConEleccion;
    }

    public List<int[]> getHilos() {
        List<int[]> copia = new ArrayList<int[]>();
        for (int[] secuencia : hilos) {
            copia.add(secuencia.clone());
        }
        return copia;
    }

    public String getPolitica() {
        return politica;
    }

    public long[] getTiempos() {
        return tiempos.clone();
    }

    public long getDuracionMs() {
        return duracionMs;
    }

    public int getVerificaciones() {
        return verificaciones;
    }

    public int getViolaciones() {
        return violaciones;
    }

    public Map<String, Integer> getConteos() {
        return new LinkedHashMap<String, Integer>(conteos);
    }
}
