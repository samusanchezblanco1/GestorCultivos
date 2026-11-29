package com.example.plantaciones.ui;

import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

/** Prototipo: mapa de OpenStreetMap con Leaflet dentro de un WebView. */
public class MapaView extends BorderPane {

    private final WebView vista = new WebView();
    private final WebEngine motor = vista.getEngine();
    private final Label estado = new Label("Elige la herramienta del polígono en el mapa y dibuja una finca.");

    // Referencia fuerte: si solo la guardara JavaScript, el recolector de basura de Java podría eliminarla.
    private final Puente puente = new Puente();

    public MapaView() {
        // OpenStreetMap exige que cada aplicación se identifique con un User-Agent propio y estable
        motor.setUserAgent("GestorCultivos/1.0 (proyecto personal de portfolio)");

        // Cuando la página termina de cargar, le damos a JavaScript acceso al objeto "puente"
        motor.getLoadWorker().stateProperty().addListener((obs, antes, ahora) -> {
            if (ahora == Worker.State.SUCCEEDED) {
                JSObject ventana = (JSObject) motor.executeScript("window");
                ventana.setMember("puente", puente);
            } else if (ahora == Worker.State.FAILED) {
                estado.setText("No se pudo cargar la página del mapa.");
            }
        });

        var recurso = getClass().getResource("/mapa/mapa.html");
        if (recurso == null) {
            estado.setText("Falta el archivo /mapa/mapa.html en resources.");
        } else {
            motor.load(recurso.toExternalForm());
        }

        Button espana = new Button("Centrar en España");
        espana.setOnAction(e -> motor.executeScript("irA(40.4, -3.7, 6)"));

        HBox barra = new HBox(16, estado, espana);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setPadding(new Insets(12, 16, 12, 16));

        setTop(barra);
        // Cuando cambia el tamaño del WebView, le decimos a Leaflet que vuelva a medir
        vista.widthProperty().addListener((obs, antes, ahora) -> reajustar());
        vista.heightProperty().addListener((obs, antes, ahora) -> reajustar());
        setCenter(vista);
    }

    /** Los métodos públicos de esta clase se pueden llamar desde JavaScript como puente.metodo(...). */
    public class Puente {
        public void poligono(double hectareas, int vertices, String puntosJson) {
            estado.setText(String.format("Finca dibujada: %.2f ha · %d vértices", hectareas, vertices));
            System.out.println("[mapa] puntos: " + puntosJson);
        }

        public void registro(String mensaje) {
            System.out.println("[mapa] " + mensaje);
        }
    }
    private void reajustar() {
        if (motor.getLoadWorker().getState() == Worker.State.SUCCEEDED) {
            motor.executeScript("if (window.mapa) { mapa.invalidateSize(); }");
        }
    }
}