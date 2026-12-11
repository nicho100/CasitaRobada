package ar.edu.casitaRobada.juego.vista;

import ar.edu.casitaRobada.juego.modelo.*;
import java.util.Scanner;

public class VistaConsola{
    private final Scanner scanner = new Scanner(System.in);

    public void mostrarEstado(Partida partida) {
        Jugador actual = partida.getJugadorActual();
        System.out.println("\n=== TURNO DE " + actual.getNombre().toUpperCase() + " ===\n");

        Carta[] mano = actual.getMano();
        boolean manoVacia = mano[0] == null && mano[1] == null && mano[2] == null;

        System.out.println("TU MANO:");
        if (manoVacia) {
            System.out.println("  [No tenés cartas - Pasás turno automáticamente]\n");
        } else {
            for (int i = 0; i < 3; i++) {
                String texto = (mano[i] != null) ? mano[i].getCarta() : "[Vacía]";
                System.out.println("  " + (i + 1) + ". " + texto);
            }
            System.out.println();
        }

        // Mesa
        System.out.println("MESA:");
        Carta[] mesaCartas = partida.getMesa().obtenerCartas();
        if (mesaCartas.length == 0) {
            System.out.println("  [Vacía]\n");
        } else {
            for (int i = 0; i < mesaCartas.length; i++) {
                System.out.println("  " + (i + 1) + ". " + mesaCartas[i].getCarta());
            }
            System.out.println();
        }

        // Casitas rivales
        System.out.println("CASITAS RIVAL:");
        for (Jugador rival : partida.getRivales()) {
            Casita casita = (Casita) rival.getCasita();
            String tope = casita.getTope() != null ? casita.getTope().getCarta() : "Vacía";
            System.out.println("  " + rival.getNombre() + ": " + tope + " (" + casita.getCantidad() + ")");
        }

        if (!manoVacia) {
            System.out.println("\n0. Salir de la partida");
        }
    }

    public void mostrarFinPartida(Partida partida) {
        System.out.println("\n=== PARTIDA TERMINADA ===");
        for (String linea : partida.getLog()) {
            if (linea.contains("GANADOR") || linea.contains("EMPATE") || linea.contains("FIN DE PARTIDA")) {
                System.out.println(">>> " + linea);
            }
        }
        System.out.print("\nPresiona ENTER para volver al menú...");
        scanner.nextLine();
    }

    // =============== MÉTODOS PARA PEDIR INPUT ===============
    public int pedirOpcion(String mensaje, int min, int max) {
        System.out.print(mensaje);
        while (true) {
            try {
                int num = Integer.parseInt(scanner.nextLine().trim());
                if (num >= min && num <= max) return num;
                System.out.print("Debe ser entre " + min + " y " + max + ": ");
            } catch (Exception e) {
                System.out.print("Número inválido, intenta de nuevo: ");
            }
        }
    }

    public String pedirNombreJugador(int numero) {
        System.out.print("Nombre del jugador " + numero + ": ");
        String nombre = scanner.nextLine().trim();
        return nombre.isEmpty() ? "Jugador " + numero : nombre;
    }

}

