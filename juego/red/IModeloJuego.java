package ar.edu.casitaRobada.juego.red;

import ar.edu.unlu.rmimvc.observer.IObservableRemoto;

import java.rmi.Remote;
import java.rmi.RemoteException;

/** Métodos públicos del modelo remoto (todos pueden fallar por la red). */
public interface IModeloJuego extends IObservableRemoto, Remote {

    /**
     * Registra un jugador y devuelve su índice (-1 en partida local, donde un solo
     * controlador maneja a todos). Lanza IllegalArgumentException / IllegalStateException
     * con un mensaje legible si no se puede.
     */
    int registrarJugador(String nombre) throws RemoteException;

    /** indiceObjetivo = índice absoluto del jugador al que se le roba la casita, o -1. */
    void jugarTurno(int idJugador, int indiceCarta, String accion, int indiceObjetivo) throws RemoteException;

    /** Estado visible para ese jugador (su mano, la mesa y las casitas). */
    EstadoJuego obtenerEstado(int idJugador) throws RemoteException;

    void desconectar(int idJugador) throws RemoteException;
}