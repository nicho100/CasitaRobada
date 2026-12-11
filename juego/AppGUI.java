package ar.edu.casitaRobada.juego;

import ar.edu.casitaRobada.juego.controlador.ControladorGUI;
import ar.edu.casitaRobada.juego.vista.VistaGUI;
import javafx.application.Application;
import javafx.stage.Stage;

public class AppGUI extends Application {
    private ControladorGUI controlador;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        VistaGUI vista = new VistaGUI(stage);
        controlador = new ControladorGUI(vista);
        vista.mostrarMenu();
        stage.show();
    }

    @Override
    public void stop() {
        if (controlador != null) controlador.salir();
        System.exit(0); // cierra también los hilos de RMI
    }
}