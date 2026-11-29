package com.example.plantaciones.ui;

import com.example.plantaciones.db.ArbolDao;
import com.example.plantaciones.db.PlantacionDao;
import com.example.plantaciones.model.Plantacion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class PlantacionesView extends BorderPane {

    private final PlantacionDao plantaciones = new PlantacionDao();
    private final ArbolDao arboles = new ArbolDao();
    private final FlowPane tarjetas = new FlowPane(24, 24);
    private final Label resumen = new Label();
    private final Consumer<Plantacion> alAbrir;

    public PlantacionesView(Consumer<Plantacion> alAbrir) {
        this.alAbrir = alAbrir;

        Label titulo = new Label("Fincas");
        titulo.getStyleClass().add("titulo-pantalla");
        resumen.getStyleClass().add("subtitulo");
        VBox titulos = new VBox(4, titulo, resumen);

        Button nueva = new Button("+ Nueva finca");
        nueva.getStyleClass().add("primario");
        nueva.setOnAction(e -> nuevaPlantacion());
        Button variedades = new Button("Variedades");
        variedades.setOnAction(e -> new VariedadesDialog().mostrar());
        HBox botones = new HBox(8, variedades, nueva);

        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);   // el espacio sobrante empuja los botones a la derecha
        HBox cabecera = new HBox(titulos, relleno, botones);
        cabecera.setAlignment(Pos.BOTTOM_LEFT);
        cabecera.setPadding(new Insets(32, 40, 16, 40));

        tarjetas.setPadding(new Insets(8, 40, 32, 40));
        ScrollPane scroll = new ScrollPane(tarjetas);
        scroll.setFitToWidth(true);

        setTop(cabecera);
        setCenter(scroll);
        recargar();
    }

    public void recargar() {
        tarjetas.getChildren().clear();
        List<Plantacion> lista = plantaciones.listar();

        double totalHectareas = 0;
        long totalManzanos = 0;
        for (Plantacion p : lista) {
            ArbolDao.Progreso progreso = arboles.progreso(p.id());
            totalHectareas += p.hectareas();
            totalManzanos += progreso.total();
            tarjetas.getChildren().add(new TarjetaPlantacion(
                    p, progreso, this::actualizar, this::borrar, alAbrir));
        }
        resumen.setText(String.format("%d fincas · %.1f ha · %,d manzanos",
                lista.size(), totalHectareas, totalManzanos));

        if (lista.isEmpty()) {
            Label vacio = new Label("Todavía no hay fincas. Pulsa «+ Nueva finca».");
            vacio.getStyleClass().add("texto-suave");
            tarjetas.getChildren().add(vacio);
        }
    }

    private void actualizar(Plantacion p) {
        plantaciones.actualizar(p);
    }

    private void borrar(Plantacion p) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Borrar «" + p.nombre() + "» con todas sus filas, árboles y producción?",
                ButtonType.OK, ButtonType.CANCEL);
        confirmacion.setHeaderText(null);
        Optional<ButtonType> respuesta = confirmacion.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
            plantaciones.borrar(p.id());
            recargar();
        }
    }

    private void nuevaPlantacion() {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nueva finca");

        TextField nombre = new TextField();
        nombre.setPromptText("Ej.: Finca El Valle");
        TextField hectareas = new TextField();
        hectareas.setPromptText("Ej.: 2,5");

        GridPane rejilla = new GridPane();
        rejilla.setHgap(10);
        rejilla.setVgap(10);
        rejilla.setPadding(new Insets(16));
        rejilla.addRow(0, new Label("Nombre"), nombre);
        rejilla.addRow(1, new Label("Hectáreas"), hectareas);

        dialogo.getDialogPane().setContent(rejilla);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> respuesta = dialogo.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
            String texto = nombre.getText().trim();
            Double ha = parsear(hectareas.getText());
            if (texto.isEmpty() || ha == null) {
                alerta("Introduce un nombre y unas hectáreas válidas (un número mayor que 0).");
                return;
            }
            plantaciones.insertar(new Plantacion(0, texto, "", null, ha));
            recargar();
        }
    }

    private static Double parsear(String texto) {
        try {
            double valor = Double.parseDouble(texto.trim().replace(',', '.'));
            return valor > 0 ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void alerta(String mensaje) {
        new Alert(Alert.AlertType.INFORMATION, mensaje).showAndWait();
    }
}