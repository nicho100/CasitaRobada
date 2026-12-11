package ar.edu.casitaRobada.juego.red;

import java.io.Serializable;
import java.util.List;

/**
 * "Foto" del juego que se envía a cada cliente (local o por RMI).
 * Solo contiene lo que ese jugador puede ver: su propia mano, la mesa y las casitas.
 */
public record EstadoJuego(
        boolean esperandoJugadores,
        String mensajeEspera,
        List<JugadorVista> jugadores,
        int turnoActual,
        int miIndice,          // -1 = modo local (se muestra la mano del jugador de turno)
        CartaVista[] mano,     // null en las posiciones vacías
        CartaVista[] mesa,
        boolean terminada,
        List<String> log,
        String mensaje) implements Serializable {

    public record CartaVista(int numero, String palo) implements Serializable {
        @Override
        public String toString() {
            return numero + " de " + palo;
        }
    }

    public record JugadorVista(String nombre, int cantidadCasita, CartaVista tope,
                               int fallos, int puntaje) implements Serializable {
    }

    public boolean esMiTurno() {
        return miIndice < 0 || miIndice == turnoActual;
    }

    public static EstadoJuego espera(String texto) {
        return new EstadoJuego(true, texto, List.of(), 0, -1,
                new CartaVista[0], new CartaVista[0], false, List.of(), "");
    }
}