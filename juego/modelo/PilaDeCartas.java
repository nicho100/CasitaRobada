package ar.edu.casitaRobada.juego.modelo;
import java.io.Serializable;

public abstract class PilaDeCartas implements Serializable {
    private static final long serialVersionUID = 1L;
    protected static final int maximoCartas = 48;
    protected Carta[] cartas;
    protected int cantidad;

    public PilaDeCartas() {
        this.cartas = new Carta[maximoCartas];
        this.cantidad = 0;
    }

    // === MÉTODOS COMUNES ===
    public boolean agregarCarta(Carta carta) {
        if (carta == null || cantidad >= maximoCartas) {
            return false;
        }
        cartas[cantidad++] = carta;
        return true;
    }

    public Carta[] obtenerCartas() {
        Carta[] copia = new Carta[cantidad];
        System.arraycopy(cartas, 0, copia, 0, cantidad);
        return copia;
    }

    public void vaciar() {
        for (int i = 0; i < cantidad; i++) {
            cartas[i] = null;
        }
        cantidad = 0;
    }

    public int getCantidad() {
        return cantidad;
    }

    public boolean estaVacia() {
        return cantidad == 0;
    }

}