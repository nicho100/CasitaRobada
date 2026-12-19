package ar.edu.casitaRobada.juego;

import ar.edu.casitaRobada.juego.controlador.ControladorConsola;
import ar.edu.casitaRobada.juego.vista.VistaConsolaGrafica;
import javafx.application.Application;
import javafx.stage.Stage;

/** Punto de entrada de la consola gráfica (MVC + RMIMVC). */
public class AppConsola extends Application {
    private ControladorConsola controlador;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        VistaConsolaGrafica vista = new VistaConsolaGrafica(stage);
        controlador = new ControladorConsola(vista);
        vista.iniciar();
        controlador.iniciar();
    }

    @Override
    public void stop() {
        if (controlador != null) controlador.cerrar();
        System.exit(0); // cierra también los hilos de RMI
    }
}
