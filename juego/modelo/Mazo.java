package ar.edu.casitaRobada.juego.modelo;

import java.util.Random;
import java.io.Serializable;

public class Mazo implements Serializable {
    private static final long serialVersionUID = 1L;
    private Carta[] cartas;
    private int posicionActual=0;
    private int maximoCartas=24;
    public Carta[] getMazo(){
        return this.cartas;
    }

    public Mazo() {
        this.cartas = new Carta[maximoCartas];
        // Llenar el mazo (ejemplo)
        String[] palos = {"oro", "espada", "copa", "basto"};
        int i = 0;
        for (String palo : palos) {
            for (int num = 1; num <=(maximoCartas/4); num++) {
                this.cartas[i++] = new Carta(num, palo);
            }
        }
    }

    public Carta[] repartir(int cantidad) {
        if (! tieneCartas()||(cantidad<=0)) {
            return null; // Mazo vacio o cantidad invalida
        }

        int cartasRestantes = cartas.length - posicionActual;
        if (cantidad > cartasRestantes) {
            cantidad = cartasRestantes; // Repartir solo las que quedan
        }

        Carta[] repartidas = new Carta[cantidad];
        for (int i = 0; i < cantidad; i++) {
            repartidas[i] = this.cartas[posicionActual];
            posicionActual++;  // "Elimina" la carta al avanzar
        }

        return repartidas;
    }
    public void mezclar() {
        Random random = new Random();
        for (int i = cartas.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Carta temp = cartas[i];
            cartas[i] = cartas[j];
            cartas[j] = temp;
        }

    }


    public boolean tieneCartas() {
        return posicionActual < cartas.length;
    }
}


