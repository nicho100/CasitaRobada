package ar.edu.casitaRobada.juego.modelo;


public class Casita extends PilaDeCartas {
    private Carta tope;

    public Casita() {
        super();  // Llama al constructor de PilaDeCartas
        this.tope = null;
    }

    @Override
    public boolean agregarCarta(Carta carta) {
        if (!super.agregarCarta(carta)) {
            return false;
        }
        tope = carta;  // ← tope siempre se actualiza
        return true;
    }

    public int agregarCartas(Carta[] nuevasCartas) {
        if (nuevasCartas == null || nuevasCartas.length == 0) {
            return 0;
        }
        int agregadas = 0;
        for (Carta c : nuevasCartas) {
            if (agregarCarta(c)) agregadas++;
            else break;
        }
        return agregadas;
    }

    @Override
    public void vaciar() {
        super.vaciar();
        tope = null;
    }

    public Carta getTope() {
        return tope;
    }
}

