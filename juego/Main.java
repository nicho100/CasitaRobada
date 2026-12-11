package ar.edu.casitaRobada.juego;

import ar.edu.casitaRobada.juego.controlador.ControladorJuego;
import ar.edu.casitaRobada.juego.vista.VistaConsola;

public class Main {
    public static void main(String[] args) {
        VistaConsola vista = new VistaConsola();
        ControladorJuego controlador = new ControladorJuego(vista);
        controlador.iniciar();
    }
}