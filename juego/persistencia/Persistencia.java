package ar.edu.casitaRobada.juego.persistencia;

import ar.edu.casitaRobada.juego.modelo.Partida;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** Guarda y carga la partida en un archivo (serialización de Java). */
public final class Persistencia {
    private static final Path ARCHIVO = Paths.get("partida_guardada.dat");

    private Persistencia() {}

    public static synchronized void guardar(Partida partida) {
        Path tmp = Paths.get(ARCHIVO + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) {
            out.writeObject(partida);
        } catch (IOException e) {
            System.err.println("No se pudo guardar la partida: " + e.getMessage());
            return;
        }
        try {
            Files.move(tmp, ARCHIVO, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("No se pudo guardar la partida: " + e.getMessage());
        }
    }

    public static synchronized Partida cargar() throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(ARCHIVO))) {
            return (Partida) in.readObject();
        }
    }

    public static boolean existe() {
        return Files.exists(ARCHIVO);
    }

    public static synchronized void borrar() {
        try {
            Files.deleteIfExists(ARCHIVO);
        } catch (IOException ignorada) {
        }
    }
}