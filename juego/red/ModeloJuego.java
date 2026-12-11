package ar.edu.casitaRobada.juego.red;

import ar.edu.casitaRobada.juego.modelo.Carta;
import ar.edu.casitaRobada.juego.modelo.Casita;
import ar.edu.casitaRobada.juego.modelo.Jugador;
import ar.edu.casitaRobada.juego.modelo.Partida;
import ar.edu.casitaRobada.juego.persistencia.Persistencia;
import ar.edu.casitaRobada.juego.red.EstadoJuego.CartaVista;
import ar.edu.casitaRobada.juego.red.EstadoJuego.JugadorVista;
import ar.edu.unlu.rmimvc.observer.ObservableRemoto;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Modelo que vive en el servidor. Hereda de ObservableRemoto (RMIMVC), que se
 * encarga de manejar a los observadores remotos. Envuelve a la Partida, administra
 * la sala de espera, guarda la partida en disco después de cada jugada y le avisa
 * a todos los controladores cuando algo cambia.
 *
 * Como la notificación es la misma para todos, el aviso no lleva datos:
 * cada controlador pide después su propio estado con obtenerEstado(id).
 */
public class ModeloJuego extends ObservableRemoto implements IModeloJuego {

    private Partida partida;
    private final boolean modoLocal;
    private final int cantidadEsperada;
    private final List<String> nombres = new ArrayList<>();   // sala de espera (partida nueva en red)
    private final Set<Integer> conectados = new HashSet<>();
    private String aviso = "";

    /** Nueva partida en red: se crea cuando se conectaron todos los jugadores. */
    public ModeloJuego(int cantidadJugadores) {
        if (cantidadJugadores < 2 || cantidadJugadores > 4) {
            throw new IllegalArgumentException("La cantidad de jugadores debe ser de 2 a 4");
        }
        this.modoLocal = false;
        this.cantidadEsperada = cantidadJugadores;
    }

    /** Partida ya creada (nueva local o cargada del disco). */
    public ModeloJuego(Partida partida, boolean modoLocal) {
        this.partida = partida;
        this.modoLocal = modoLocal;
        this.cantidadEsperada = partida.getJugadores().length;
        Persistencia.guardar(partida);
    }

    @Override
    public synchronized int registrarJugador(String nombre) {
        if (modoLocal) {
            conectados.add(-1);
            notificar();
            return -1;
        }

        nombre = (nombre == null) ? "" : nombre.trim();
        int id;

        if (partida == null) {
            // Nueva partida: se van ocupando lugares en orden de llegada
            if (nombres.contains(nombre)) {
                throw new IllegalArgumentException("Ya hay un jugador con el nombre \"" + nombre + "\".");
            }
            if (nombres.size() >= cantidadEsperada) {
                throw new IllegalStateException("La partida ya está completa.");
            }
            if (nombre.isEmpty()) nombre = "Jugador " + (nombres.size() + 1);
            nombres.add(nombre);
            id = nombres.size() - 1;
            conectados.add(id);

            if (nombres.size() == cantidadEsperada) {
                Jugador[] js = new Jugador[cantidadEsperada];
                for (int i = 0; i < js.length; i++) js[i] = new Jugador(nombres.get(i));
                partida = new Partida(js);
                Persistencia.guardar(partida);
            }
        } else {
            // Partida cargada o en curso: el jugador se identifica por nombre (sirve para reconectarse)
            Jugador[] js = partida.getJugadores();
            id = -1;
            for (int i = 0; i < js.length; i++) {
                if (js[i].getNombre().equalsIgnoreCase(nombre)) { id = i; break; }
            }
            if (id < 0) {
                List<String> posibles = new ArrayList<>();
                for (Jugador j : js) posibles.add(j.getNombre());
                throw new IllegalArgumentException("No hay un jugador llamado \"" + nombre
                        + "\" en esta partida. Jugadores: " + String.join(", ", posibles) + ".");
            }
            conectados.add(id);
        }

        aviso = "";
        notificar();
        return id;
    }

    @Override
    public synchronized void jugarTurno(int idJugador, int indiceCarta, String accion, int indiceObjetivo) {
        if (!listo() || partida.isPartidaTerminada()) return;

        int turno = partida.getTurnoActual();
        if (!modoLocal && idJugador != turno) {
            throw new IllegalStateException("No es tu turno.");
        }

        // El cliente manda el índice absoluto; Partida espera el índice dentro de la lista de rivales
        int rival = (indiceObjetivo < 0 || indiceObjetivo == turno) ? -1
                : (indiceObjetivo > turno ? indiceObjetivo - 1 : indiceObjetivo);

        aviso = "";
        partida.jugarTurno(indiceCarta, accion, rival);

        if (partida.isPartidaTerminada()) Persistencia.borrar();
        else Persistencia.guardar(partida);

        notificar();
    }

    @Override
    public synchronized EstadoJuego obtenerEstado(int idJugador) {
        return construirEstado(idJugador);
    }

    @Override
    public synchronized void desconectar(int idJugador) {
        if (!conectados.remove(idJugador) || modoLocal) return;
        String quien = "Un jugador";
        if (partida != null && idJugador >= 0 && idJugador < partida.getJugadores().length) {
            quien = partida.getJugadores()[idJugador].getNombre();
        } else if (idJugador >= 0 && idJugador < nombres.size()) {
            quien = nombres.get(idJugador);
        }
        aviso = quien + " se desconectó. La partida queda guardada.";
        notificar();
    }

    // ---------------- internos ----------------

    private boolean listo() {
        return partida != null && (modoLocal || conectados.size() == partida.getJugadores().length);
    }

    private void notificar() {
        try {
            notificarObservadores(Evento.ESTADO_CAMBIADO);
        } catch (RemoteException e) {
            System.err.println("No se pudo notificar a un observador: " + e.getMessage());
        }
    }

    private EstadoJuego construirEstado(int id) {
        if (!listo()) {
            int total = (partida == null) ? cantidadEsperada : partida.getJugadores().length;
            return EstadoJuego.espera("Esperando jugadores... (" + conectados.size() + "/" + total + " conectados)");
        }

        Jugador[] js = partida.getJugadores();
        List<JugadorVista> vistas = new ArrayList<>();
        for (Jugador j : js) {
            Casita c = (Casita) j.getCasita();
            vistas.add(new JugadorVista(j.getNombre(), c.getCantidad(), aVista(c.getTope()),
                    j.getIntentosFallidos(), j.obtenerPuntaje()));
        }

        int turno = partida.getTurnoActual();
        Carta[] m = js[id < 0 ? turno : id].getMano();
        CartaVista[] mano = new CartaVista[m.length];
        for (int i = 0; i < m.length; i++) mano[i] = aVista(m[i]);

        Carta[] mesaC = partida.getMesa().obtenerCartas();
        CartaVista[] mesa = new CartaVista[mesaC.length];
        for (int i = 0; i < mesaC.length; i++) mesa[i] = aVista(mesaC[i]);

        String mensaje = aviso.isEmpty() ? partida.getUltimoMensaje() : aviso;
        return new EstadoJuego(false, "", vistas, turno, id, mano, mesa,
                partida.isPartidaTerminada(), partida.getLog(), mensaje);
    }

    private CartaVista aVista(Carta c) {
        return c == null ? null : new CartaVista(c.getNumero(), c.getPalo());
    }
}