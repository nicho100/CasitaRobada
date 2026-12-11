package ar.edu.casitaRobada.juego.modelo;
import java.io.Serializable;
public class Jugador implements Serializable{
    private static final long serialVersionUID = 1L;
    private String nombre;
    private int intentosFallidos;
    private Carta[] mano;
    private PilaDeCartas casita;

    public Jugador(String nombre) {
        this.nombre = nombre;
        this.intentosFallidos = 0;
        this.mano = new Carta[3];
        this.casita = new Casita();
    }

    public void agregarCartaMano(Carta carta, int indice) {
        mano[indice] = carta;
    }

    public void descartarCartaDeMano(Carta cartaDescartada) {
        if (cartaDescartada == null) return;

        int indiceEncontrado = -1;

        // Buscar la carta
        for (int i = 0; i < mano.length; i++) {
            if (mano[i] == cartaDescartada) {
                indiceEncontrado = i;
                break;
            }
        }

        // Si no se encontró salir
        if (indiceEncontrado == -1) return;

        // Desplazar a la izquierda
        for (int i = indiceEncontrado; i < mano.length - 1; i++) {
            mano[i] = mano[i + 1];
        }

        // Poner null al final
        mano[mano.length - 1] = null;
    }

    public void reducirPuntaje() {
            intentosFallidos++;
    }

    public PilaDeCartas getCasita() {
        return casita;
    }

    public String getNombre(){
        return nombre;
    }

    public int obtenerPuntaje() {
        if (casita == null) {
            return intentosFallidos;  // Solo puntaje base si no hay casita
        }
        return  casita.getCantidad()-intentosFallidos;
    }

    public int getIntentosFallidos() {
        return this.intentosFallidos;
    }

    public boolean robarCasita(Jugador rival, Carta cartaJugada) {
        // Validaciones
        if (rival == null || cartaJugada == null) {
            return false;
        }


        Casita casitaRival = (Casita) rival.getCasita();

        // Validar tope
        if (casitaRival.getTope() == null) {
            return false;
        }

        // si el numero coincide se agregan las cartas del rival a la casita
        if (cartaJugada.getNumero() == casitaRival.getTope().getNumero()) {
            // 1. Robar todas las cartas
            Casita miCasita = (Casita) this.casita;
            Carta[] cartasRobadas = casitaRival.obtenerCartas();
            miCasita.agregarCartas(cartasRobadas);

            //vaciar casita del rival
            casitaRival.vaciar();

            //cartajugada es el nuevo tope
            this.casita.agregarCarta(cartaJugada);

            return true;
        } else {
            return false;
        }
    }

    public Carta[] getMano(){
        return mano;
    }

}