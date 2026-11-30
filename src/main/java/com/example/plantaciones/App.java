package com.example.plantaciones;

import com.example.plantaciones.db.Database;
import com.example.plantaciones.model.Plantacion;
import com.example.plantaciones.ui.Cabecera.Seccion;
import com.example.plantaciones.ui.DetalleView;
import com.example.plantaciones.ui.EstadisticasView;
import com.example.plantaciones.ui.MarcoApp;
import com.example.plantaciones.ui.PlantacionesView;
import com.example.plantaciones.ui.MapaView;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class App extends Application {

    private MarcoApp marco;

    @Override
    public void start(Stage stage) {
        Database.inicializar();

        // this::cambiarSeccion = "cuando se pulse una pestaña, llama a mi método cambiarSeccion"
        marco = new MarcoApp(this::cambiarSeccion);
        mostrarLista();

        Scene escena = new Scene(marco, 1280, 800);
        escena.getStylesheets().add(getClass().getResource("/estilos.css").toExternalForm());

        stage.setScene(escena);
        stage.setTitle("Gestor de plantaciones");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.show();
    }

    private void cambiarSeccion(Seccion seccion) {
        switch (seccion) {
            case INICIO -> mostrarLista();
            case MAPAS -> marco.mostrar(new MapaView(this::mostrarDetalle));
            case ESTADISTICAS -> marco.mostrar(new EstadisticasView());
        }
    }

    private void mostrarLista() {
        marco.mostrar(new PlantacionesView(this::mostrarDetalle));
    }

    private void mostrarDetalle(Plantacion plantacion) {
        marco.mostrar(new DetalleView(plantacion, this::mostrarLista));
    }

    /** Pantalla vacía de relleno hasta que construyamos las reales. */
    private Node pantallaProvisional(String titulo) {
        Label texto = new Label(titulo + " · próximamente");
        texto.getStyleClass().add("texto-suave");
        return new StackPane(texto);   // StackPane centra su contenido por defecto
    }
}