package ar.edu.casitaRobada.juego.vista;

import ar.edu.casitaRobada.juego.controlador.ControladorGUI;
import ar.edu.casitaRobada.juego.red.EstadoJuego;
import ar.edu.casitaRobada.juego.red.EstadoJuego.CartaVista;
import ar.edu.casitaRobada.juego.red.EstadoJuego.JugadorVista;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Vista JavaFX (sin FXML): arma todas las pantallas por código. */
public class VistaGUI {

    public record DatosRed(String nombre, int cantidad, String ipServidor, int puertoServidor,
                           String miIp, int miPuerto) {}

    private static final String FONDO = "-fx-background-color: #1e5b3a;";

    private final Stage stage;
    private ControladorGUI controlador;

    private EstadoJuego ultimoEstado;
    private int cartaSeleccionada = -1;
    private int turnoPrevio = -2;

    public VistaGUI(Stage stage) {
        this.stage = stage;
        stage.setTitle("Casita Robada");
        stage.setScene(new Scene(new VBox(), 940, 720));
    }

    public void setControlador(ControladorGUI controlador) {
        this.controlador = controlador;
    }

    private void setRoot(Parent p) {
        stage.getScene().setRoot(p);
    }

    // ================= Menú =================

    public void mostrarMenu() {
        ultimoEstado = null;
        turnoPrevio = -2;
        cartaSeleccionada = -1;

        Button nueva = boton("Nueva partida", controlador::nuevaPartida);
        Button continuar = boton("Continuar partida", controlador::continuarPartida);
        continuar.setDisable(!controlador.hayPartidaGuardada());
        Button unirse = boton("Unirse a partida en red", controlador::unirseAPartida);
        Button salir = boton("Salir", controlador::salir);
        for (Button b : List.of(nueva, continuar, unirse, salir)) b.setMinWidth(280);

        VBox caja = new VBox(16, etiqueta("CASITA ROBADA", 42, true), nueva, continuar, unirse, salir);
        caja.setAlignment(Pos.CENTER);
        caja.setStyle(FONDO);
        setRoot(caja);
    }

    public void mostrarEspera(String texto) {
        Button cancelar = boton("Cancelar y volver al menú", controlador::volverAlMenu);
        Label ayuda = etiqueta("Los demás jugadores deben elegir \"Unirse a partida en red\"\n"
                + "e ingresar la IP del anfitrión.", 14, false);
        ayuda.setStyle(ayuda.getStyle() + "-fx-text-alignment: center;");
        VBox caja = new VBox(18, etiqueta(texto, 22, true), ayuda, cancelar);
        caja.setAlignment(Pos.CENTER);
        caja.setStyle(FONDO);
        setRoot(caja);
    }

    // ================= Pantalla de juego =================

    public void mostrarEstado(EstadoJuego e) {
        if (e.esperandoJugadores()) {
            mostrarEspera(e.mensajeEspera());
            return;
        }
        ultimoEstado = e;
        if (e.turnoActual() != turnoPrevio) cartaSeleccionada = -1;
        turnoPrevio = e.turnoActual();

        boolean puedeJugar = e.esMiTurno() && !e.terminada();
        List<JugadorVista> js = e.jugadores();
        String nombreTurno = js.get(e.turnoActual()).nombre();

        String titulo;
        if (e.terminada()) titulo = "Partida terminada";
        else if (e.miIndice() < 0) titulo = "Turno de " + nombreTurno;
        else titulo = puedeJugar ? "¡Es tu turno!" : "Esperando a " + nombreTurno + "...";

        VBox arriba = new VBox(4, etiqueta(titulo, 26, true), etiqueta(e.mensaje() == null ? "" : e.mensaje(), 14, false));
        arriba.setAlignment(Pos.CENTER);
        arriba.setPadding(new Insets(12));

        // Mesa
        FlowPane mesa = new FlowPane(10, 10);
        mesa.setAlignment(Pos.CENTER);
        if (e.mesa().length == 0) mesa.getChildren().add(etiqueta("(mesa vacía)"));
        for (CartaVista c : e.mesa()) mesa.getChildren().add(nodoCarta(c, false));

        // Jugadores / casitas
        FlowPane panelJug = new FlowPane(12, 12);
        panelJug.setAlignment(Pos.CENTER);
        for (int i = 0; i < js.size(); i++) {
            JugadorVista j = js.get(i);
            String nombre = j.nombre() + (i == e.miIndice() ? " (vos)" : "") + (i == e.turnoActual() ? "  ◀" : "");
            Node tope = (j.tope() != null) ? nodoCarta(j.tope(), false) : nodoCartaVacia();
            Label datos = etiqueta("Cartas: " + j.cantidadCasita() + "   Fallos: " + j.fallos()
                    + "\nPuntaje: " + j.puntaje());
            VBox caja = new VBox(6, etiqueta(nombre, 15, true), tope, datos);
            caja.setAlignment(Pos.CENTER);
            caja.setPadding(new Insets(10));
            caja.setStyle("-fx-background-color: rgba(0,0,0,0.25); -fx-background-radius: 10;"
                    + (i == e.turnoActual() ? "-fx-border-color: #f5c518; -fx-border-width: 2; -fx-border-radius: 10;" : ""));
            panelJug.getChildren().add(caja);
        }

        VBox centro = new VBox(14, etiqueta("MESA", 16, true), mesa,
                etiqueta("CASITAS", 16, true), panelJug);
        centro.setAlignment(Pos.TOP_CENTER);
        centro.setPadding(new Insets(10));
        ScrollPane scroll = new ScrollPane(centro);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        // Mano
        HBox manoBox = new HBox(12);
        manoBox.setAlignment(Pos.CENTER);
        for (int i = 0; i < e.mano().length; i++) {
            CartaVista c = e.mano()[i];
            Node n = (c == null) ? nodoCartaVacia() : nodoCarta(c, i == cartaSeleccionada);
            if (c != null && puedeJugar) {
                final int idx = i;
                n.setCursor(Cursor.HAND);
                n.setOnMouseClicked(ev -> {
                    cartaSeleccionada = idx;
                    mostrarEstado(ultimoEstado);
                });
            }
            manoBox.getChildren().add(n);
        }

        Button robar = boton("Robar casita", this::accionRobar);
        Button tomar = boton("Tomar de la mesa", () -> jugar("TOMAR_MESA", -1));
        Button dejar = boton("Dejar en la mesa", () -> jugar("DEJAR_EN_MESA", -1));
        for (Button b : List.of(robar, tomar, dejar)) {
            b.setMinWidth(170);
            b.setDisable(!puedeJugar || cartaSeleccionada < 0);
        }
        HBox acciones = new HBox(12, robar, tomar, dejar);
        acciones.setAlignment(Pos.CENTER);

        Button menu = boton("Volver al menú (la partida se guarda sola)", controlador::volverAlMenu);

        String tituloMano = (e.miIndice() < 0) ? "MANO DE " + nombreTurno.toUpperCase() : "TU MANO";
        VBox abajo = new VBox(10, etiqueta(tituloMano, 16, true), manoBox, acciones, menu);
        abajo.setAlignment(Pos.CENTER);
        abajo.setPadding(new Insets(12));
        abajo.setStyle("-fx-background-color: rgba(0,0,0,0.2);");

        BorderPane root = new BorderPane();
        root.setTop(arriba);
        root.setCenter(scroll);
        root.setBottom(abajo);
        root.setStyle(FONDO);
        setRoot(root);
    }

    public void mostrarFin(EstadoJuego e) {
        mostrarEstado(e);
        List<String> log = e.log();
        int desde = 0;
        for (int i = 0; i < log.size(); i++) {
            if (log.get(i).contains("FIN DE PARTIDA")) desde = i;
        }
        Alert a = new Alert(Alert.AlertType.INFORMATION, String.join("\n", log.subList(desde, log.size())));
        a.setTitle("Casita Robada");
        a.setHeaderText("Partida terminada");
        a.showAndWait();
        controlador.volverAlMenu();
    }

    private void jugar(String accion, int objetivo) {
        int carta = cartaSeleccionada;
        cartaSeleccionada = -1;
        mostrarEstado(ultimoEstado); // deshabilita los botones hasta que llegue el nuevo estado
        controlador.jugar(carta, accion, objetivo);
    }

    private void accionRobar() {
        EstadoJuego e = ultimoEstado;
        List<Integer> candidatos = new ArrayList<>();
        List<String> etiquetas = new ArrayList<>();
        for (int i = 0; i < e.jugadores().size(); i++) {
            JugadorVista j = e.jugadores().get(i);
            if (i != e.turnoActual() && j.tope() != null) {
                candidatos.add(i);
                etiquetas.add(j.nombre() + " (tope: " + j.tope() + ", " + j.cantidadCasita() + " cartas)");
            }
        }
        if (candidatos.isEmpty()) {
            mostrarAviso("No hay rivales con casita para robar.");
            return;
        }
        ChoiceDialog<String> d = new ChoiceDialog<>(etiquetas.get(0), etiquetas);
        d.setTitle("Robar casita");
        d.setHeaderText("¿A quién le robás la casita?");
        d.setContentText("Rival:");
        d.showAndWait().ifPresent(sel -> jugar("ROBAR_CASITA", candidatos.get(etiquetas.indexOf(sel))));
    }

    // ================= Cartas =================

    private Node nodoCarta(CartaVista c, boolean seleccionada) {
        String color = colorPalo(c.palo());
        Label num = new Label(String.valueOf(c.numero()));
        num.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label palo = new Label(c.palo());
        palo.setStyle("-fx-font-size: 13px; -fx-text-fill: " + color + ";");
        VBox v = new VBox(4, num, palo);
        v.setAlignment(Pos.CENTER);
        v.setMinSize(80, 110);
        v.setPrefSize(80, 110);
        v.setMaxSize(80, 110);
        v.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-radius: 8;"
                + "-fx-border-color: " + (seleccionada ? "#f5c518" : "#444444") + ";"
                + "-fx-border-width: " + (seleccionada ? 4 : 1) + ";");
        return v;
    }

    private Node nodoCartaVacia() {
        VBox v = new VBox(etiqueta("vacío"));
        v.setAlignment(Pos.CENTER);
        v.setMinSize(80, 110);
        v.setPrefSize(80, 110);
        v.setMaxSize(80, 110);
        v.setStyle("-fx-border-color: rgba(255,255,255,0.5); -fx-border-style: dashed; -fx-border-radius: 8;");
        return v;
    }

    private String colorPalo(String palo) {
        return switch (palo) {
            case "oro" -> "#c99a00";
            case "espada" -> "#1a4fa0";
            case "copa" -> "#b3202a";
            case "basto" -> "#2e7d32";
            default -> "#000000";
        };
    }

    // ================= Utilidades de UI =================

    private Button boton(String texto, Runnable accion) {
        Button b = new Button(texto);
        b.setStyle("-fx-font-size: 15px;");
        b.setOnAction(ev -> accion.run());
        return b;
    }

    private Label etiqueta(String texto) {
        return etiqueta(texto, 14, false);
    }

    private Label etiqueta(String texto, int tam, boolean negrita) {
        Label l = new Label(texto);
        l.setStyle("-fx-text-fill: white; -fx-font-size: " + tam + "px; -fx-font-weight: "
                + (negrita ? "bold" : "normal") + ";");
        return l;
    }

    // ================= Diálogos =================

    public void mostrarError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public void mostrarAviso(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public boolean confirmar(String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    /** Devuelve "LOCAL", "RED" o null si cancela. */
    public String pedirModo() {
        ButtonType local = new ButtonType("Local (mismo equipo)");
        ButtonType red = new ButtonType("En red (soy el anfitrión)");
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "", local, red, ButtonType.CANCEL);
        a.setTitle("Modo de juego");
        a.setHeaderText("¿Cómo querés jugar?");
        Optional<ButtonType> r = a.showAndWait();
        if (r.isEmpty() || r.get() == ButtonType.CANCEL) return null;
        return r.get() == local ? "LOCAL" : "RED";
    }

    /** Pide cantidad y nombres de jugadores. Devuelve null si cancela. */
    public String[] pedirNombresLocal() {
        List<Integer> opciones = List.of(2, 3, 4);
        ChoiceDialog<Integer> dc = new ChoiceDialog<>(2, opciones);
        dc.setTitle("Nueva partida");
        dc.setHeaderText("¿Cuántos jugadores?");
        dc.setContentText("Cantidad:");
        Optional<Integer> cant = dc.showAndWait();
        if (cant.isEmpty()) return null;

        String[] nombres = new String[cant.get()];
        for (int i = 0; i < nombres.length; i++) {
            TextInputDialog dn = new TextInputDialog("Jugador " + (i + 1));
            dn.setTitle("Nueva partida");
            dn.setHeaderText("Nombre del jugador " + (i + 1));
            Optional<String> n = dn.showAndWait();
            if (n.isEmpty()) return null;
            nombres[i] = n.get().trim().isEmpty() ? "Jugador " + (i + 1) : n.get().trim();
        }
        return nombres;
    }

    /**
     * Datos para jugar en red. esCliente=false: anfitrión (miIp/puertoServidor son los del servidor).
     * esCliente=true: se pide además la IP/puerto del anfitrión y el puerto propio.
     * Devuelve null si cancela.
     */
    public DatosRed pedirDatosRed(String titulo, boolean pedirCantidad, boolean esCliente) {
        Dialog<DatosRed> d = new Dialog<>();
        d.setTitle(titulo);
        d.setHeaderText(titulo);

        TextField nombre = new TextField();
        nombre.setPromptText("Tu nombre");
        Spinner<Integer> cant = new Spinner<>(2, 4, 2);
        TextField ipServidor = new TextField("localhost");
        TextField puertoServidor = new TextField("8888");
        TextField miIp = new TextField("localhost");
        TextField miPuerto = new TextField("9999");

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(20));
        int fila = 0;
        g.addRow(fila++, new Label("Tu nombre:"), nombre);
        if (pedirCantidad) g.addRow(fila++, new Label("Cantidad de jugadores:"), cant);
        if (esCliente) {
            g.addRow(fila++, new Label("IP del anfitrión:"), ipServidor);
            g.addRow(fila++, new Label("Puerto del anfitrión:"), puertoServidor);
            g.addRow(fila++, new Label("Tu IP:"), miIp);
            g.addRow(fila, new Label("Tu puerto:"), miPuerto);
        } else {
            g.addRow(fila++, new Label("Tu IP (la que usarán los demás):"), miIp);
            g.addRow(fila, new Label("Puerto del servidor:"), puertoServidor);
        }

        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.setResultConverter(bt -> bt == ButtonType.OK
                ? new DatosRed(nombre.getText().trim(), cant.getValue(), ipServidor.getText().trim(),
                puerto(puertoServidor.getText(), 8888), miIp.getText().trim(),
                puerto(miPuerto.getText(), 9999))
                : null);
        return d.showAndWait().orElse(null);
    }

    private int puerto(String texto, int porDefecto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }
}