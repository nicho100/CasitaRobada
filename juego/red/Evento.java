package ar.edu.casitaRobada.juego.red;

import java.io.Serializable;

/** Lo que el modelo le avisa a los controladores. Cada uno pide después su propio estado. */
public enum Evento implements Serializable {
    ESTADO_CAMBIADO
}