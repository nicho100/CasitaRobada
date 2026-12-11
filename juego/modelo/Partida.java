package ar.edu.casitaRobada.juego.modelo;

import ar.edu.casitaRobada.juego.observer.Observable;
import ar.edu.casitaRobada.juego.observer.Observador;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;


public class Partida implements Observable, Serializable {
    private static final long serialVersionUID = 1L;

    // Los observadores (vistas/controladores/servidor) NO se guardan en disco
    private transient List<Observador> observadores;
    private Mazo mazo;
    private Jugador[] jugadores;
    private int turnoActual;
    private PilaDeCartas mesa;
    private boolean partidaTerminada;
    private List<String> log;
    private String ultimoMensaje = "";

    public Partida(Jugador[] jugadores) {
        if (jugadores == null || jugadores.length < 2 || jugadores.length > 4) {
            throw new IllegalArgumentException("2-4 jugadores");
        }
        this.observadores = new ArrayList<>();
        this.jugadores = jugadores;
        this.mazo = new Mazo();
        this.mazo.mezclar();
        this.turnoActual = 0;
        this.mesa = new CartaEnMesa();
        this.partidaTerminada = false;
        this.log = new ArrayList<>();

        inicializarPartida();
    }

    // Al leer la partida desde disco hay que recrear la lista transient
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        observadores = new ArrayList<>();
    }

    private void inicializarPartida() {
        // 4 cartas a la mesa
        Carta[] cuatro = mazo.repartir(4);
        for (Carta c : cuatro) if (c != null) mesa.agregarCarta(c);
        log.add("Inicio: 4 cartas en la mesa.");

        // 3 cartas a cada jugador
        for (Jugador j : jugadores) {
            for (int i = 0; i < 3 && mazo.tieneCartas(); i++) {
                Carta c = mazo.repartir(1)[0];
                j.agregarCartaMano(c, i);
            }
        }
        log.add("Inicio: 3 cartas a cada jugador.");
    }

    private void repartir(Jugador jugador) {
        for (int i = 0; i < 3 && mazo.tieneCartas(); i++) {
            Carta c = mazo.repartir(1)[0];
            jugador.agregarCartaMano(c, i);
        }
        log.add(jugador.getNombre() + " recibió 3 cartas nuevas.");
    }

    // === JUGAR TURNO ===
    public void jugarTurno(int indiceCarta, String accionElegida, int indiceRival) {
        if (partidaTerminada) return;

        Jugador jugadorActual = jugadores[turnoActual];
        Carta[] mano = jugadorActual.getMano();
        if (indiceCarta < 0 || indiceCarta > 2 || mano[indiceCarta] == null) return;

        Carta carta = mano[indiceCarta];
        Jugador[] rivales = getRivales();
        Jugador rival = (indiceRival >= 0 && indiceRival < rivales.length) ? rivales[indiceRival] : null;
        String nombre = jugadorActual.getNombre();

        switch (accionElegida.toUpperCase()) {
            case "ROBAR_CASITA":
                if (!jugadorActual.robarCasita(rival, carta)) {
                    jugadorActual.reducirPuntaje();
                    ultimoMensaje = nombre + " falló: la carta no coincide con el tope de la casita (-1 punto).";
                } else {
                    jugadorActual.descartarCartaDeMano(carta);
                    ultimoMensaje = nombre + " le robó la casita a " + rival.getNombre() + ".";
                }
                break;

            case "TOMAR_MESA":
                Carta cartaTomada = ((CartaEnMesa) mesa).quitarCarta(carta);
                if (cartaTomada == null) {
                    jugadorActual.reducirPuntaje();
                    ultimoMensaje = nombre + " falló: la carta no coincide con ninguna de la mesa (-1 punto).";
                } else {
                    jugadorActual.descartarCartaDeMano(carta);
                    jugadorActual.getCasita().agregarCarta(cartaTomada);
                    jugadorActual.getCasita().agregarCarta(carta);
                    ultimoMensaje = nombre + " tomó el " + cartaTomada.getCarta() + " de la mesa.";
                }
                break;

            case "DEJAR_EN_MESA":
            default:
                mesa.agregarCarta(carta);
                jugadorActual.descartarCartaDeMano(carta);
                ultimoMensaje = nombre + " dejó el " + carta.getCarta() + " en la mesa.";
                break;
        }
        log.add(ultimoMensaje);
        System.out.println("\n" + ultimoMensaje);

        if (!tieneCartasEnMano(jugadorActual)) {
            repartir(jugadorActual);
        }

        siguienteTurno();
        verificarFinPartida();
        if (!partidaTerminada) saltearJugadoresSinCartas();
        notificarObservadores();
    }

    public void siguienteTurno() {
        turnoActual = (turnoActual + 1) % jugadores.length;
    }

    // Si el mazo se acabó, algunos jugadores pueden quedarse sin cartas: se los saltea
    private void saltearJugadoresSinCartas() {
        for (int i = 0; i < jugadores.length && !tieneCartasEnMano(jugadores[turnoActual]); i++) {
            siguienteTurno();
        }
    }

    private void verificarFinPartida() {
        if (mazo.tieneCartas()) return;

        for (Jugador j : jugadores) {
            if (tieneCartasEnMano(j)) return;
        }

        partidaTerminada = true;
        calcularGanadorFinal();
    }

    private boolean tieneCartasEnMano(Jugador j) {
        for (Carta c : j.getMano()) if (c != null) return true;
        return false;
    }

    private void calcularGanadorFinal() {
        log.add("=== FIN DE PARTIDA ===");
        Jugador ganador = null;
        int maxPuntos = -1;
        for (Jugador j : jugadores) {
            int puntos = j.obtenerPuntaje();
            log.add(j.getNombre() + ": " + puntos + " puntos");
            if (puntos > maxPuntos) {
                maxPuntos = puntos;
                ganador = j;
            }
            else if (puntos == maxPuntos) ganador = null;
        }
        if (ganador != null)
            log.add("¡GANADOR: " + ganador.getNombre() + " con " + maxPuntos + " puntos! con " + ganador.getIntentosFallidos() + " fallos");
        else
            log.add("¡EMPATE!");
    }

    @Override
    public void agregarObservador(Observador observador) {
        observadores.add(observador);
    }

    @Override
    public void quitarObservador(Observador observador) {
        observadores.remove(observador);
    }

    @Override
    public void notificarObservadores() {
        for (Observador observador : new ArrayList<>(observadores)) {
            observador.actualizar();
        }
    }


    // === GETTERS ===
    public Jugador[] getRivales() {
        List<Jugador> otros = new ArrayList<>();
        for (Jugador j : jugadores) {
            if (j != jugadores[turnoActual]) otros.add(j);
        }
        return otros.toArray(new Jugador[0]);
    }
    public Jugador getJugadorActual() {
        return jugadores[turnoActual];
    }
    public int getTurnoActual() { return turnoActual; }
    public Jugador[] getJugadores() {
        return jugadores.clone();
    }
    public boolean isPartidaTerminada() {
        return partidaTerminada;
    }
    public List<String> getLog() { return new ArrayList<>(log); }
    public String getUltimoMensaje() { return ultimoMensaje; }
    public PilaDeCartas getMesa() { return mesa; }
}
