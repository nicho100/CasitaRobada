package ar.edu.casitaRobada.juego.modelo;
import java.io.Serializable;

public class Carta implements Serializable {
    private static final long serialVersionUID = 1L;
    private int numero;
    private String palo;

    public Carta(int numero, String palo) {
        this.numero = numero;
        this.palo = palo;
    }
    public int getNumero(){
        return this.numero;
    }
    public String getPalo(){return this.palo;}
    public String getCarta(){
        return (this.numero +" "+this.palo);
    }
}
