package ar.edu.casitaRobada.juego.modelo;

public class CartaEnMesa extends PilaDeCartas {
    //constructor
    public CartaEnMesa() {
        super();
    }
    //recibe la carta del jugador y si hay una carta con el mismo numero la devuelve y la saca de la mesa
    public Carta quitarCarta(Carta carta) {
        if (carta == null || cantidad == 0) return null;

        for (int i = 0; i < cantidad; i++) {
            if (cartas[i].getNumero() == carta.getNumero()) {
                Carta removida = cartas[i];
                // Mover todas hacia atrás
                System.arraycopy(cartas, i + 1, cartas, i, cantidad - i - 1);
                cartas[--cantidad] = null;
                return removida;
            }
        }
        return null;
    }

}
