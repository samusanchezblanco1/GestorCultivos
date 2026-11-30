package com.example.plantaciones.ui;

import com.example.plantaciones.db.FilaDao;
import com.example.plantaciones.db.PlantacionDao;
import com.example.plantaciones.db.TramoDao;
import com.example.plantaciones.db.VariedadDao;
import com.example.plantaciones.model.Fila;
import com.example.plantaciones.model.Plantacion;
import com.example.plantaciones.model.Tramo;
import com.example.plantaciones.model.Variedad;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Panel lateral con los detalles de la finca seleccionada en el mapa. */
public class PanelFinca extends VBox {

    private final PlantacionDao plantaciones = new PlantacionDao();
    private final FilaDao filas = new FilaDao();
    private final TramoDao tramos = new TramoDao();
    private final VariedadDao variedadDao = new VariedadDao();

    private final TextField nombre = new TextField();
    private final TextArea descripcion = new TextArea();
    private final Label superficie = new Label();
    private final TextField entreArboles = new TextField();
    private final TextField alBorde = new TextField();
    private final Label tituloFilas = new Label();
    private final VBox listaFilas = new VBox(6);

    private final Consumer<Plantacion> alGuardar;
    private final Consumer<Plantacion> alAbrirDetalle;
    private Plantacion actual;

    public PanelFinca(Consumer<Plantacion> alGuardar, Consumer<Plantacion> alAbrirDetalle, Runnable alCerrar) {
        this.alGuardar = alGuardar;
        this.alAbrirDetalle = alAbrirDetalle;

        getStyleClass().add("panel-mapa");
        setPrefWidth(340);
        setMinWidth(340);
        setMaxWidth(340);
        setMaxHeight(Double.MAX_VALUE);

        // ---- Cabecera
        Label titulo = new Label("Detalles de la finca");
        titulo.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        Button cerrar = new Button();
        cerrar.setGraphic(Iconos.trazo(Iconos.CERRAR, 16, Color.web("#5C675C")));
        cerrar.setAccessibleText("Cerrar panel");
        cerrar.setOnAction(e -> alCerrar.run());
        Region hueco = new Region();
        HBox.setHgrow(hueco, Priority.ALWAYS);
        HBox cabecera = new HBox(titulo, hueco, cerrar);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.setPadding(new Insets(10, 8, 10, 18));
        cabecera.getStyleClass().add("panel-mapa-cabecera");

        // ---- Campos
        descripcion.setPrefRowCount(2);
        descripcion.setWrapText(true);
        Label etiquetaSuperficie = new Label("Superficie dibujada");
        etiquetaSuperficie.getStyleClass().add("subtitulo");
        superficie.setStyle("-fx-font-weight: bold;");
        Region h2 = new Region();
        HBox.setHgrow(h2, Priority.ALWAYS);
        HBox cajaSuperficie = new HBox(etiquetaSuperficie, h2, superficie);
        cajaSuperficie.getStyleClass().add("dato-caja");

        entreArboles.setPrefWidth(100);
        alBorde.setPrefWidth(100);
        HBox distancias = new HBox(12,
                campo("Entre árboles (m)", entreArboles),
                campo("Al borde (m)", alBorde));

        VBox formulario = new VBox(12,
                campo("Nombre", nombre),
                campo("Descripción", descripcion),
                cajaSuperficie,
                distancias);
        formulario.setPadding(new Insets(16, 18, 0, 18));

        // ---- Filas
        tituloFilas.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
        Button gestionar = new Button("Gestionar filas");
        gestionar.setOnAction(e -> alAbrirDetalle.accept(actual));
        Region h3 = new Region();
        HBox.setHgrow(h3, Priority.ALWAYS);
        HBox cabeceraFilas = new HBox(tituloFilas, h3, gestionar);
        cabeceraFilas.setAlignment(Pos.CENTER_LEFT);

        ScrollPane scroll = new ScrollPane(listaFilas);
        scroll.setFitToWidth(true);
        VBox bloqueFilas = new VBox(10, cabeceraFilas, scroll);
        bloqueFilas.setPadding(new Insets(16, 18, 0, 18));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox.setVgrow(bloqueFilas, Priority.ALWAYS);

        // ---- Pie
        Button guardar = new Button("Guardar cambios");
        guardar.getStyleClass().add("primario");
        guardar.setMaxWidth(Double.MAX_VALUE);
        guardar.setOnAction(e -> guardar());
        HBox pie = new HBox(guardar);
        HBox.setHgrow(guardar, Priority.ALWAYS);
        pie.setPadding(new Insets(14, 18, 16, 18));

        getChildren().addAll(cabecera, formulario, bloqueFilas, pie);
        setVisible(false);
        setManaged(false);
    }

    private VBox campo(String texto, javafx.scene.Node control) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("subtitulo");
        VBox caja = new VBox(5, etiqueta, control);
        HBox.setHgrow(caja, Priority.ALWAYS);
        return caja;
    }

    /** Muestra el panel con los datos de esta finca. */
    public void mostrar(Plantacion p) {
        actual = p;
        nombre.setText(p.nombre());
        descripcion.setText(p.descripcion() == null ? "" : p.descripcion());
        superficie.setText(String.format("%.2f ha", p.hectareas()));
        entreArboles.setText(String.format("%.1f", p.distanciaArboles()));
        alBorde.setText(String.format("%.1f", p.distanciaBorde()));
        cargarFilas(p);

        setVisible(true);
        setManaged(true);
        Platform.runLater(() -> {
            nombre.requestFocus();
            nombre.selectAll();
        });
    }

    public void ocultar() {
        setVisible(false);
        setManaged(false);
    }

    private void cargarFilas(Plantacion p) {
        Map<Long, Variedad> variedadesPorId = new HashMap<>();
        for (Variedad v : variedadDao.listar()) {
            variedadesPorId.put(v.id(), v);
        }
        Map<Long, List<Tramo>> tramosPorFila = new HashMap<>();
        for (Tramo t : tramos.listarPorPlantacion(p.id())) {
            tramosPorFila.computeIfAbsent(t.filaId(), k -> new ArrayList<>()).add(t);
        }

        List<Fila> lista = filas.listarPorPlantacion(p.id());
        tituloFilas.setText("Filas (" + lista.size() + ")");
        listaFilas.getChildren().clear();
        if (lista.isEmpty()) {
            Label vacio = new Label("Esta finca no tiene filas todavía.");
            vacio.getStyleClass().add("subtitulo");
            listaFilas.getChildren().add(vacio);
            return;
        }
        for (Fila f : lista) {
            int arboles = 0;
            Set<String> nombres = new LinkedHashSet<>();
            for (Tramo t : tramosPorFila.getOrDefault(f.id(), List.of())) {
                arboles += t.numArboles();
                Variedad v = variedadesPorId.get(t.variedadId());
                nombres.add(v == null ? "?" : v.nombre());
            }
            Label numero = new Label("Fila " + f.numero());
            numero.setStyle("-fx-font-weight: bold;");
            numero.setPrefWidth(60);
            Label variedades = new Label(String.join(", ", nombres));
            variedades.getStyleClass().add("subtitulo");
            Region h = new Region();
            HBox.setHgrow(h, Priority.ALWAYS);
            Label total = new Label(arboles + " árboles");
            total.getStyleClass().add("subtitulo");
            HBox fila = new HBox(8, numero, variedades, h, total);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.getStyleClass().add("fila-mapa");
            listaFilas.getChildren().add(fila);
        }
    }

    private void guardar() {
        String texto = nombre.getText().trim();
        Double entre = decimal(entreArboles.getText());
        Double borde = decimal(alBorde.getText());
        if (texto.isEmpty() || entre == null || entre <= 0 || borde == null) {
            new Alert(Alert.AlertType.INFORMATION,
                    "Escribe un nombre y revisa las distancias: entre árboles mayor que 0 y al borde no negativa.")
                    .showAndWait();
            return;
        }
        Plantacion nueva = new Plantacion(actual.id(), texto, descripcion.getText().trim(), actual.rutaFoto(),
                actual.hectareas(), actual.fechaPlantacion(), entre, borde);
        plantaciones.actualizar(nueva);
        actual = nueva;
        alGuardar.accept(nueva);
    }

    private static Double decimal(String texto) {
        try {
            double valor = Double.parseDouble(texto.trim().replace(',', '.'));
            return (valor >= 0 && Double.isFinite(valor)) ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}