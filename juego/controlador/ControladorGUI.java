package ar.edu.casitaRobada.juego.controlador;

import ar.edu.casitaRobada.juego.modelo.Jugador;
import ar.edu.casitaRobada.juego.modelo.Partida;
import ar.edu.casitaRobada.juego.persistencia.Persistencia;
import ar.edu.casitaRobada.juego.red.EstadoJuego;
import ar.edu.casitaRobada.juego.red.IModeloJuego;
import ar.edu.casitaRobada.juego.red.ModeloJuego;
import ar.edu.casitaRobada.juego.vista.VistaGUI;
import ar.edu.casitaRobada.juego.vista.VistaGUI.DatosRed;
import ar.edu.unlu.rmimvc.RMIMVCException;
import ar.edu.unlu.rmimvc.cliente.Cliente;
import ar.edu.unlu.rmimvc.cliente.IControladorRemoto;
import ar.edu.unlu.rmimvc.observer.IObservableRemoto;
import ar.edu.unlu.rmimvc.servidor.Servidor;
import javafx.application.Platform;

import java.rmi.RemoteException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Controlador de la GUI. Implementa IControladorRemoto: la librería RMIMVC lo expone
 * en la red para que el modelo (que vive en el servidor) le avise de los cambios.
 *
 * Importante: actualizar() se ejecuta dentro de una llamada remota del servidor, así que
 * NO consulta al modelo en ese momento (se bloquearían mutuamente). Solo encola el
 * refresco en otro hilo.
 */
public class ControladorGUI implements IControladorRemoto {

    private final VistaGUI vista;
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "casita-controlador");
        t.setDaemon(true);
        return t;
    });

    private volatile IModeloJuego modelo;
    private volatile int miId = -1;
    private volatile boolean registrado;   // hasta que no estoy registrado, ignoro las notificaciones
    private boolean finMostrado;

    public ControladorGUI(VistaGUI vista) {
        this.vista = vista;
        vista.setControlador(this);
    }

    // ================= IControladorRemoto (lo llama la librería) =================

    @Override
    public <T extends IObservableRemoto> void setModeloRemoto(T modeloRemoto) throws RemoteException {
        this.modelo = (IModeloJuego) modeloRemoto;
    }

    @Override
    public void actualizar(IObservableRemoto observable, Object cambio) throws RemoteException {
        if (!registrado) return;
        hilo.submit(this::refrescar);
    }

    // ================= Acciones del menú =================

    public boolean hayPartidaGuardada() {
        return Persistencia.existe();
    }

    public void nuevaPartida() {
        if (Persistencia.existe() && !vista.confirmar(
                "Ya hay una partida guardada. Si empezás una nueva, se va a reemplazar.\n¿Continuar?")) return;
        String modo = vista.pedirModo();
        if (modo == null) return;

        try {
            if (modo.equals("LOCAL")) {
                String[] nombres = vista.pedirNombresLocal();
                if (nombres == null) return;
                Jugador[] jugadores = new Jugador[nombres.length];
                for (int i = 0; i < nombres.length; i++) jugadores[i] = new Jugador(nombres[i]);
                iniciarLocal(new Partida(jugadores));
            } else {
                DatosRed d = vista.pedirDatosRed("Crear partida en red", true, false);
                if (d == null) return;
                iniciarAnfitrion(new ModeloJuego(d.cantidad()), d);
            }
        } catch (Exception e) {
            cerrarConexion();
            vista.mostrarError(describir(e));
        }
    }

    public void continuarPartida() {
        if (!Persistencia.existe()) {
            vista.mostrarError("No hay ninguna partida guardada.");
            return;
        }
        try {
            Partida partida = Persistencia.cargar();
            String modo = vista.pedirModo();
            if (modo == null) return;
            if (modo.equals("LOCAL")) {
                iniciarLocal(partida);
            } else {
                DatosRed d = vista.pedirDatosRed("Continuar partida en red (usá el nombre de tu jugador)", false, false);
                if (d == null) return;
                iniciarAnfitrion(new ModeloJuego(partida, false), d);
            }
        } catch (Exception e) {
            cerrarConexion();
            vista.mostrarError("No se pudo continuar la partida:\n" + describir(e));
        }
    }

    public void unirseAPartida() {
        DatosRed d = vista.pedirDatosRed("Unirse a partida en red", false, true);
        if (d == null) return;
        cerrarConexion();
        try {
            Cliente cliente = new Cliente(d.miIp(), d.miPuerto(), d.ipServidor(), d.puertoServidor());
            cliente.iniciar(this); // la librería llama a setModeloRemoto() y nos suscribe al modelo
            registrarse(d.nombre());
        } catch (Exception e) {
            cerrarConexion();
            vista.mostrarError(describir(e));
        }
    }

    public void volverAlMenu() {
        cerrarConexion();
        vista.mostrarMenu();
    }

    public void salir() {
        cerrarConexion();
        Platform.exit();
    }

    // ================= Jugadas =================

    public void jugar(int carta, String accion, int objetivo) {
        final IModeloJuego m = modelo;
        final int id = miId;
        if (m == null) return;
        hilo.submit(() -> {
            try {
                m.jugarTurno(id, carta, accion, objetivo);
            } catch (Exception e) {
                Platform.runLater(() -> vista.mostrarError(describir(e)));
            }
        });
    }

    // ================= Internos =================

    private void iniciarLocal(Partida partida) throws Exception {
        cerrarConexion();
        ModeloJuego m = new ModeloJuego(partida, true);
        modelo = m;
        m.agregarObservador(this); // en modo local lo hacemos a mano: no hay Cliente ni red
        registrarse("");
    }

    private void iniciarAnfitrion(ModeloJuego m, DatosRed d) throws Exception {
        cerrarConexion();
        Servidor servidor = new Servidor(d.miIp(), d.puertoServidor());
        servidor.iniciar(m);       // publica el modelo en la red
        modelo = m;
        m.agregarObservador(this); // el anfitrión juega directo contra su propio modelo
        vista.mostrarEspera("Partida abierta en " + d.miIp() + ":" + d.puertoServidor() + ".");
        registrarse(d.nombre());
    }

    private void registrarse(String nombre) throws RemoteException {
        miId = modelo.registrarJugador(nombre);
        registrado = true;
        finMostrado = false;
        hilo.submit(this::refrescar); // las notificaciones anteriores se ignoraron: pido el estado ahora
    }

    private void refrescar() {
        final IModeloJuego m = modelo;
        if (m == null) return;
        try {
            EstadoJuego e = m.obtenerEstado(miId);
            Platform.runLater(() -> {
                if (modelo == null) return; // ya volvimos al menú
                if (e.terminada()) {
                    if (finMostrado) return;
                    finMostrado = true;
                    vista.mostrarFin(e);
                } else {
                    vista.mostrarEstado(e);
                }
            });
        } catch (Exception ex) {
            Platform.runLater(() -> vista.mostrarError(describir(ex)));
        }
    }

    private void cerrarConexion() {
        IModeloJuego m = modelo;
        int id = miId;
        registrado = false;
        modelo = null;
        miId = -1;
        finMostrado = false;
        try {
            if (m != null) m.desconectar(id);
        } catch (Exception ignorada) {
        }
    }

    private String describir(Exception e) {
        if (e instanceof RMIMVCException) return "Error de conexión (RMIMVC): " + e.getMessage();
        if (e instanceof RemoteException) return "No se pudo comunicar con el anfitrión (¿IP, puerto o firewall?).";
        return e.getMessage() != null ? e.getMessage() : e.toString();
    }
}