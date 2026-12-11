package ar.edu.casitaRobada.juego.controlador;
import java.util.ArrayList;
import ar.edu.casitaRobada.juego.modelo.*;
import ar.edu.casitaRobada.juego.observer.Observador;
import ar.edu.casitaRobada.juego.persistencia.Persistencia;
import ar.edu.casitaRobada.juego.vista.VistaConsola;
import java.util.List;
import java.util.Scanner;

public class ControladorJuego implements Observador {
    private Partida modelo;
    private VistaConsola vista;
    private Scanner scanner = new Scanner(System.in);


    public ControladorJuego(VistaConsola vista) {
        this.vista = vista;

    }

    public void iniciar() {
        while (true) {
            System.out.println("\n=== CASITA ROBADA ===");
            System.out.println("1. Nueva partida");
            System.out.println("2. Continuar partida" + (Persistencia.existe() ? "" : " (no hay partida guardada)"));
            System.out.println("3. Salir");
            int opcion = vista.pedirOpcion("Elige opción: ", 1, 3);

            switch (opcion) {
                case 1 -> nuevaPartida();
                case 2 -> continuarPartida();
                case 3 -> { System.out.println("¡Gracias por jugar!"); return; }
            }
        }
    }

    private void nuevaPartida() {
        if (Persistencia.existe()) {
            System.out.println("\nYa hay una partida guardada. Si empezás una nueva, se va a reemplazar.");
            int confirmar = vista.pedirOpcion("1. Continuar con la nueva  2. Cancelar: ", 1, 2);
            if (confirmar == 2) return;
        }

        int num = vista.pedirOpcion("¿Cuántos jugadores? (2-4): ", 2, 4);
        Jugador[] jugadores = new Jugador[num];
        for (int i = 0; i < num; i++) {
            String nombre = vista.pedirNombreJugador(i + 1);
            jugadores[i] = new Jugador(nombre);
        }

        modelo = new Partida(jugadores);
        modelo.agregarObservador(this);
        Persistencia.guardar(modelo);
        actualizar();
        jugarPartida();
    }

    private void continuarPartida() {
        if (!Persistencia.existe()) {
            System.out.println("\nNo hay ninguna partida guardada.");
            return;
        }
        try {
            modelo = Persistencia.cargar();
        } catch (Exception e) {
            System.out.println("\nNo se pudo cargar la partida: " + e.getMessage());
            return;
        }
        System.out.println("\nPartida cargada.");
        modelo.agregarObservador(this);
        actualizar();
        jugarPartida();
    }

    private void jugarPartida() {
        while (!modelo.isPartidaTerminada()) {
            Jugador actual = modelo.getJugadorActual();
            Carta[] mano = actual.getMano();
            boolean vacia = mano[0] == null && mano[1] == null && mano[2] == null;

            if (vacia) {
                System.out.println("\n¡" + actual.getNombre() + " no tiene cartas! Pasando turno...");
                try { Thread.sleep(1500); } catch (Exception e) {}
                modelo.siguienteTurno();
                Persistencia.guardar(modelo);
                modelo.notificarObservadores();
                continue;
            }

            int input = vista.pedirOpcion("Elige carta (1-3) o 0 para salir: ", 0, 3);
            if (input == 0) {
                salirAlMenu();
                return;
            }

            int cartaIdx = input - 1;
            while (mano[cartaIdx] == null) {
                System.out.println("¡Posición vacía!");
                input = vista.pedirOpcion("Elige carta válida (1-3) o 0 para salir: ", 0, 3);
                if (input == 0) { salirAlMenu(); return; }
                cartaIdx = input - 1;
            }

            System.out.println("1. Robar casita\n2. Tomar mesa\n3. Dejar en mesa");
            int accion = vista.pedirOpcion("Tu opción: ", 1, 3);
            String accionStr = switch (accion) {
                case 1 -> "ROBAR_CASITA";
                case 2 -> "TOMAR_MESA";
                default -> "DEJAR_EN_MESA";
            };

            if (accionStr.equals("ROBAR_CASITA")) {
                robarCasitaInteractivo(cartaIdx);
            } else {
                modelo.jugarTurno(cartaIdx, accionStr, 0);
            }

            // Guardar después de cada jugada
            Persistencia.guardar(modelo);
        }

        // La partida terminó: ya no hay nada para continuar
        Persistencia.borrar();
        vista.mostrarFinPartida(modelo);
        modelo = null;
    }

    // Guarda el estado actual y vuelve al menú principal
    private void salirAlMenu() {
        Persistencia.guardar(modelo);
        System.out.println("\nPartida guardada. Saliendo al menú principal...");
        modelo.quitarObservador(this);
        modelo = null;
    }


    private void robarCasitaInteractivo(int cartaIndex) {
        Jugador[] rivales = modelo.getRivales();
        List<Integer> rivalesConCasita = new ArrayList<>();

        System.out.println("\nRivales con casita:");
        for (int i = 0; i < rivales.length; i++) {
            Casita casita = (Casita) rivales[i].getCasita();
            if (!casita.estaVacia()) {
                rivalesConCasita.add(i);
                System.out.println((rivalesConCasita.size()) + ". " + rivales[i].getNombre() +
                        " (Tope: " + casita.getTope().getCarta() + ")");
            }
        }

        if (rivalesConCasita.isEmpty()) {
            System.out.println("¡No hay rivales con casita para robar!");
            return;
        }

        System.out.print("Elige rival: ");
        int rivalOpcion = vista.pedirOpcion("Elige un rival: ",1, rivalesConCasita.size()) - 1;
        int rivalIndex = rivalesConCasita.get(rivalOpcion);

        modelo.jugarTurno(cartaIndex, "ROBAR_CASITA", rivalIndex);
    }

    @Override
    public void actualizar() {
        if(modelo!=null){
            vista.mostrarEstado(modelo);
        }
    }
}