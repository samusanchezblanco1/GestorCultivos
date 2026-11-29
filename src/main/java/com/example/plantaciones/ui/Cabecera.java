package com.example.plantaciones.ui;

import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

public class Cabecera extends HBox {

    /** Las tres secciones principales. Un enum es una lista cerrada de valores con nombre. */
    public enum Seccion {
        INICIO("Inicio"), MAPAS("Mapas"), ESTADISTICAS("Estadísticas");

        private final String texto;
        Seccion(String texto) { this.texto = texto; }   // constructor del enum
        public String texto() { return texto; }
    }

    public Cabecera(Consumer<Seccion> alCambiar) {
        getStyleClass().add("cabecera");

        Label titulo = new Label("Plantaciones",
                IconoArbol.crear(28, Color.web("#E4E7E1"), Color.web("#C4CAC1")));
        titulo.getStyleClass().add("titulo-app");
        titulo.setGraphicTextGap(10);

        // ToggleGroup: de los botones del grupo, solo uno puede estar marcado a la vez
        ToggleGroup grupo = new ToggleGroup();
        HBox menu = new HBox(4);
        ToggleButton primera = null;

        for (Seccion s : Seccion.values()) {
            ToggleButton b = new ToggleButton(s.texto());
            b.getStyleClass().add("pestana");
            b.setToggleGroup(grupo);
            b.setUserData(s);              // guardamos la sección dentro del botón
            menu.getChildren().add(b);
            if (primera == null) primera = b;
        }

        // Marcamos "Inicio" ANTES de añadir el listener, para que no avise al arrancar
        primera.setSelected(true);

        grupo.selectedToggleProperty().addListener((observado, anterior, nuevo) -> {
            if (nuevo == null) {
                anterior.setSelected(true);   // pulsar la pestaña activa no puede dejarla sin marcar
            } else {
                alCambiar.accept((Seccion) nuevo.getUserData());
            }
        });

        getChildren().addAll(titulo, menu);
    }
}