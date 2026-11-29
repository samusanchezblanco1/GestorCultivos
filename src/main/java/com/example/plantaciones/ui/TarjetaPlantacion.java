package com.example.plantaciones.ui;

import com.example.plantaciones.db.ArbolDao;
import com.example.plantaciones.model.Plantacion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

public class TarjetaPlantacion extends VBox {

    private static final double ANCHO = 380;
    private static final double ALTO_FOTO = 120;

    private Plantacion actual;
    private final StackPane zonaFoto = new StackPane();
    private final Button botonFoto = new Button();
    private final Consumer<Plantacion> alActualizar;

    public TarjetaPlantacion(Plantacion plantacion,
                             ArbolDao.Progreso progreso,
                             Consumer<Plantacion> alActualizar,
                             Consumer<Plantacion> alBorrar,
                             Consumer<Plantacion> alAbrir) {
        this.actual = plantacion;
        this.alActualizar = alActualizar;

        getStyleClass().add("tarjeta");
        setPrefWidth(ANCHO);
        setMinWidth(ANCHO);
        setMaxWidth(ANCHO);

        // ---------- Zona de la foto ----------
        zonaFoto.getStyleClass().add("tarjeta-foto");
        zonaFoto.setMinHeight(ALTO_FOTO);
        zonaFoto.setPrefHeight(ALTO_FOTO);
        zonaFoto.setMaxHeight(ALTO_FOTO);

        // Recorte con esquinas redondeadas arriba. Es más alto que la zona a propósito:
        // así las esquinas de abajo quedan fuera y solo se ven redondas las de arriba.
        // El ancho es ANCHO - 2 porque el borde de la tarjeta ocupa 1 px por cada lado.
        Rectangle recorte = new Rectangle(ANCHO - 2, ALTO_FOTO + 12);
        recorte.setArcWidth(24);
        recorte.setArcHeight(24);
        zonaFoto.setClip(recorte);

        botonFoto.setGraphic(iconoCamara());
        botonFoto.getStyleClass().add("boton-foto");
        botonFoto.setTooltip(new Tooltip("Añadir foto"));
        botonFoto.setAccessibleText("Añadir foto");
        botonFoto.setVisible(false);
        botonFoto.setOnAction(e -> elegirFoto());
        StackPane.setAlignment(botonFoto, Pos.TOP_RIGHT);
        StackPane.setMargin(botonFoto, new Insets(8));

        // El botón solo se ve mientras el ratón está sobre la zona de la foto
        zonaFoto.hoverProperty().addListener((obs, antes, ahora) -> botonFoto.setVisible(ahora));

        zonaFoto.getChildren().add(botonFoto);
        mostrarFoto();

        // ---------- Textos ----------
        TextoEditable nombre = new TextoEditable(plantacion.nombre(), "Sin nombre", false, false,
                texto -> guardar(actual.conNombre(texto)));
        nombre.estilo("-fx-font-size: 16px; -fx-font-weight: bold;");

        TextoEditable descripcion = new TextoEditable(plantacion.descripcion(),
                "Doble clic para añadir una descripción", true, true,
                texto -> guardar(actual.conDescripcion(texto)));
        descripcion.estilo("-fx-font-size: 13px; -fx-text-fill: #5C675C;");

        Label hectareas = new Label(String.format("%.2f ha", plantacion.hectareas()));
        Label manzanos = new Label(String.format("%,d manzanos", progreso.total()));
        hectareas.getStyleClass().add("tarjeta-dato");
        manzanos.getStyleClass().add("tarjeta-dato");
        HBox datos = new HBox(20, hectareas, manzanos);

        // ---------- Progreso ----------
        double fraccion = progreso.total() == 0 ? 0 : (double) progreso.recogidos() / progreso.total();

        Label etiqueta = new Label("Recogido");
        etiqueta.getStyleClass().add("texto-suave");
        Label porcentaje = new Label(progreso.total() == 0 ? "—" : String.format("%.0f %%", fraccion * 100));
        porcentaje.setStyle("-fx-font-weight: bold;");
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox filaProgreso = new HBox(etiqueta, relleno, porcentaje);

        ProgressBar barra = new ProgressBar(fraccion);
        barra.setMaxWidth(Double.MAX_VALUE);
        barra.setMinHeight(6);
        barra.setPrefHeight(6);
        String detalle = progreso.total() == 0
                ? "Sin árboles todavía"
                : String.format("%d de %d árboles recogidos", progreso.recogidos(), progreso.total());
        Tooltip.install(barra, new Tooltip(detalle));

        VBox bloqueProgreso = new VBox(6, filaProgreso, barra);

        // ---------- Botones ----------
        Button abrir = new Button("Abrir");
        abrir.getStyleClass().add("primario");
        abrir.setOnAction(e -> alAbrir.accept(actual));
        Button borrar = new Button("Borrar");
        borrar.setOnAction(e -> alBorrar.accept(actual));
        HBox botones = new HBox(8, abrir, borrar);

        VBox contenido = new VBox(12, nombre, descripcion, datos, bloqueProgreso, botones);
        contenido.setPadding(new Insets(16, 18, 16, 18));

        getChildren().addAll(zonaFoto, contenido);
    }

    private void guardar(Plantacion nueva) {
        actual = nueva;
        alActualizar.accept(nueva);
    }

    private void elegirFoto() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Elegir foto de la plantación");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imágenes", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File archivo = selector.showOpenDialog(getScene().getWindow());
        if (archivo == null) {
            return;
        }
        try {
            String ruta = Fotos.guardar(archivo, actual.id());
            guardar(actual.conFoto(ruta));
            mostrarFoto();
        } catch (IOException ex) {
            new Alert(Alert.AlertType.ERROR, "No se pudo copiar la foto: " + ex.getMessage()).showAndWait();
        }
    }

    private void mostrarFoto() {
        // Quitamos lo que hubiera, menos el botón de la cámara
        zonaFoto.getChildren().removeIf(n -> n != botonFoto);

        Node nuevo;
        Image imagen = Fotos.cargar(actual.rutaFoto());
        if (imagen != null) {
            // "Cubrir": escalamos hasta llenar la zona; lo que sobra lo recorta el clip
            double escala = Math.max(ANCHO / imagen.getWidth(), ALTO_FOTO / imagen.getHeight());
            ImageView vista = new ImageView(imagen);
            vista.setPreserveRatio(true);
            vista.setFitWidth(imagen.getWidth() * escala);
            nuevo = vista;
        } else {
            nuevo = IconoArbol.crear(44, Color.web("#9AA596"), Color.web("#B4BCB0"));
        }
        zonaFoto.getChildren().add(0, nuevo);   // posición 0 = al fondo, debajo del botón
    }

    private static Node iconoCamara() {
        SVGPath cuerpo = new SVGPath();
        cuerpo.setContent("M4 8h3l1.5-2h7L17 8h3v11H4z");
        SVGPath mas = new SVGPath();
        mas.setContent("M12 11v4M10 13h4");
        for (SVGPath p : new SVGPath[] { cuerpo, mas }) {
            p.setFill(null);
            p.setStroke(Color.web("#1F2A1F"));
            p.setStrokeWidth(1.8);
            p.setStrokeLineCap(StrokeLineCap.ROUND);
            p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        Group dibujo = new Group(cuerpo, mas);
        dibujo.setScaleX(0.75);
        dibujo.setScaleY(0.75);
        return new Group(dibujo);
    }
}