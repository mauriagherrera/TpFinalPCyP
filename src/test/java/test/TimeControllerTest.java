package test;

import org.junit.jupiter.api.Test;

import motor.TimeController;
import motor.TimeController.Ventana;

/** Pruebas de la semantica temporal: ventana [alfa, beta] desde la sensibilizacion. */
public class TimeControllerTest {
    private static int pruebas = 0;

    public static void main(String[] args) throws InterruptedException {
        probarVentana();
        probarTimestamps();
        probarMarcaDeVentana();
        probarValidaciones();

        System.out.println("\n[OK] TimeControllerTest: "
                + pruebas + " comprobaciones superadas");
    }

    private static void comprobar(boolean condicion, String descripcion) {
        pruebas++;
        if (!condicion) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        System.out.println("[OK] " + descripcion);
    }

    private static void probarVentana() throws InterruptedException {
        System.out.println("\n=== Ventana [alfa, infinito] ===");
        TimeController tiempo = new TimeController(new long[]{0, 80});

        comprobar(!tiempo.esTemporal(0), "alfa 0 y beta infinito: transicion inmediata");
        comprobar(tiempo.esTemporal(1), "alfa 80: transicion temporal");
        comprobar(tiempo.evaluarVentana(0) == Ventana.NO_TEMPORAL, "la inmediata da NO_TEMPORAL");

        tiempo.actualizarTimestamps(new boolean[]{false, false}, new boolean[]{false, true}, 0);
        comprobar(tiempo.evaluarVentana(1) == Ventana.ANTES_DE_VENTANA,
                "recien sensibilizada: ANTES_DE_VENTANA");
        long falta = tiempo.tiempoFaltante(1);
        comprobar(falta > 60 && falta <= 80, "tiempoFaltante ~ alfa (" + falta + " ms)");

        Thread.sleep(90);
        comprobar(tiempo.evaluarVentana(1) == Ventana.DENTRO_DE_VENTANA,
                "pasado alfa: DENTRO_DE_VENTANA (beta infinito: nunca se pasa)");
        comprobar(tiempo.tiempoFaltante(1) == 1, "pasado alfa, tiempoFaltante devuelve el minimo");
    }

    private static void probarTimestamps() throws InterruptedException {
        System.out.println("\n=== Timestamps: solo las que se sensibilizan de nuevo ===");
        TimeController tiempo = new TimeController(new long[]{0, 60, 60});
        tiempo.actualizarTimestamps(new boolean[3], new boolean[]{false, true, false}, -1);
        Thread.sleep(70);
        tiempo.actualizarTimestamps(new boolean[]{false, true, false},
                new boolean[]{false, true, true}, 0);
        comprobar(tiempo.evaluarVentana(1) == Ventana.DENTRO_DE_VENTANA,
                "la que seguia sensibilizada conserva su tiempo");
        comprobar(tiempo.evaluarVentana(2) == Ventana.ANTES_DE_VENTANA,
                "la que se sensibilizo recien empieza a contar");

        tiempo.actualizarTimestamps(new boolean[]{false, true, true},
                new boolean[]{false, true, true}, 1);
        comprobar(tiempo.evaluarVentana(1) == Ventana.ANTES_DE_VENTANA,
                "la recien disparada que sigue sensibilizada empieza de nuevo");
    }

    private static void probarMarcaDeVentana() {
        System.out.println("\n=== Marca de hilo esperando la ventana ===");
        TimeController tiempo = new TimeController(new long[]{0, 100});
        Thread yo = Thread.currentThread();
        Thread otro = new Thread(() -> { });

        comprobar(!tiempo.hayAlguienEsperandoVentana(1), "al principio nadie espera");
        tiempo.marcarEsperandoVentana(1, yo);
        comprobar(tiempo.hayAlguienEsperandoVentana(1), "con la marca puesta hay alguien");
        comprobar(!tiempo.hayOtroEsperandoVentana(1, yo), "para el que espera no hay 'otro'");
        comprobar(tiempo.hayOtroEsperandoVentana(1, otro), "para otro hilo si: va a la bandeja");
        tiempo.limpiarEsperandoVentana(1, otro);
        comprobar(tiempo.hayAlguienEsperandoVentana(1), "solo el duenio puede borrar la marca");
        tiempo.limpiarEsperandoVentana(1, yo);
        comprobar(!tiempo.hayAlguienEsperandoVentana(1), "el duenio la borra");
    }

    private static void probarValidaciones() {
        System.out.println("\n=== Validaciones ===");
        comprobar(rechaza(new long[]{0, -1}, null), "un alfa negativo se rechaza");
        comprobar(rechaza(new long[0], null), "un arreglo vacio se rechaza");
        comprobar(rechaza(new long[]{50}, new long[]{10}), "beta menor que alfa se rechaza");
        comprobar(rechaza(new long[]{0, 0}, new long[]{0}), "distinta cantidad de alfas y betas");
    }

    private static boolean rechaza(long[] alfas, long[] betas) {
        try {
            if (betas == null) {
                new TimeController(alfas);
            } else {
                new TimeController(alfas, betas);
            }
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    @Test
    void todasLasPruebas() throws InterruptedException {
        main(new String[0]);
    }
}
