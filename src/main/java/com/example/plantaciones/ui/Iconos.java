package com.example.plantaciones.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Iconos de línea del diseño, dibujados con rutas SVG en un lienzo de 24x24. */
public final class Iconos {

    public static final String POLIGONO = "M4 9l8-5 8 5-3 10H7z";
    public static final String LAPIZ = "M4 20l1-4L16.5 4.5a2 2 0 0 1 3 3L8 19z M14 7l3 3";
    public static final String PAPELERA = "M5 7h14 M10 7V4h4v3 M7 7l1 13h8l1-13 M10 11v6 M14 11v6";
    public static final String MAS = "M12 5v14 M5 12h14";
    public static final String MENOS = "M5 12h14";
    public static final String LUPA = "M17 11a6 6 0 1 1-12 0a6 6 0 1 1 12 0 M20 20l-4.5-4.5";
    public static final String CERRAR = "M6 6l12 12 M18 6L6 18";

    private Iconos() { }

    public static Node trazo(String ruta, double tamano, Color color) {
        // Rectángulo transparente de 24x24: fija el tamaño del icono para que todos queden centrados igual
        Rectangle caja = new Rectangle(24, 24);
        caja.setFill(Color.TRANSPARENT);

        SVGPath dibujo = new SVGPath();
        dibujo.setContent(ruta);
        dibujo.setFill(null);
        dibujo.setStroke(color);
        dibujo.setStrokeWidth(1.8);
        dibujo.setStrokeLineCap(StrokeLineCap.ROUND);
        dibujo.setStrokeLineJoin(StrokeLineJoin.ROUND);

        Group interior = new Group(caja, dibujo);
        interior.setScaleX(tamano / 24);
        interior.setScaleY(tamano / 24);
        return new Group(interior);   // el Group exterior hace que el tamaño escalado cuente en el layout
    }
}