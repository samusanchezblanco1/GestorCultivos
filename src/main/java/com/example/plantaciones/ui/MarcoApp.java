package com.example.plantaciones.ui;

import javafx.scene.Node;
import javafx.scene.layout.BorderPane;

import java.util.function.Consumer;

/** Estructura fija de la ventana: cabecera arriba y, debajo, la pantalla activa. */
public class MarcoApp extends BorderPane {

    public MarcoApp(Consumer<Cabecera.Seccion> alCambiar) {
        getStyleClass().add("marco");
        setTop(new Cabecera(alCambiar));
    }

    /** Cambia la pantalla del centro sin tocar la cabecera. */
    public void mostrar(Node pantalla) {
        setCenter(pantalla);
    }
}