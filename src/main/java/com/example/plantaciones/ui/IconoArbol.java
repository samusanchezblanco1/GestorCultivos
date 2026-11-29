package com.example.plantaciones.ui;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

/** Dibuja el árbol de la app con formas vectoriales, sin necesidad de ningún archivo de imagen. */
public final class IconoArbol {

    private IconoArbol() { }   // constructor privado: es una clase de utilidad, no se instancia

    public static Group crear(double tamano, Color copa, Color tronco) {
        // El tronco se describe con una ruta SVG (la misma del diseño, en un lienzo de 24x24)
        SVGPath t = new SVGPath();
        t.setContent("M10.6 21.5l.5-6.3-2.6-2.3.9-.9 1.7 1.5V13h1.8v1.5l1.7-1.5.9.9-2.6 2.3.5 6.3z");
        t.setFill(tronco);

        // La copa son cuatro círculos solapados: Circle(centroX, centroY, radio, color)
        Group dibujo = new Group(
                t,
                new Circle(12, 7.2, 4.6, copa),
                new Circle(7.4, 10.2, 3.9, copa),
                new Circle(16.6, 10.2, 3.9, copa),
                new Circle(12, 11.2, 4, copa));

        double escala = tamano / 24;   // el dibujo mide 24 unidades; lo escalamos al tamaño pedido
        dibujo.setScaleX(escala);
        dibujo.setScaleY(escala);

        // Truco: un Group exterior. El escalado del interior sí cuenta para el tamaño
        // del exterior, y así el icono ocupa el espacio real que le toca dentro del HBox.
        return new Group(dibujo);
    }
}