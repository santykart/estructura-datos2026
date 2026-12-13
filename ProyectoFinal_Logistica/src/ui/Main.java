package ui;

import java.io.Console;
import java.nio.charset.Charset;
import java.util.Scanner;

import persistencia.PersistenciaArchivos;

/**
 * Punto de entrada del programa.
 *
 * Compilar (desde la carpeta del proyecto):
 *   javac -encoding UTF-8 -d bin src/modelo/*.java src/estructuras/*.java src/algoritmos/*.java
 *         src/servicios/*.java src/persistencia/*.java src/ui/*.java
 * Ejecutar:
 *   java -cp bin ui.Main
 *
 * Los datos se guardan en la carpeta "datos" del directorio desde donde se ejecuta.
 */
public class Main {

    public static void main(String[] args) {
        // Se lee con la codificación de la consola para que los acentos lleguen bien
        Console consola = System.console();
        Charset codificacion = (consola != null) ? consola.charset() : Charset.defaultCharset();

        try (Scanner scanner = new Scanner(System.in, codificacion)) {
            MenuConsola menu = new MenuConsola(new LectorConsola(scanner), new PersistenciaArchivos());
            menu.iniciar();
        }
    }
}
