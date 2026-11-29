package com.example.plantaciones.ui;

import com.example.plantaciones.db.PlantacionDao;
import com.example.plantaciones.db.ProduccionAnualDao;
import com.example.plantaciones.db.VariedadDao;
import com.example.plantaciones.model.Plantacion;
import com.example.plantaciones.model.ProduccionAnual;
import com.example.plantaciones.model.Variedad;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Consumer;

/** Ventana para anotar los kilos totales de cada variedad en un año. */
public class KilosAnualesDialog {

    private final ProduccionAnualDao dao = new ProduccionAnualDao();
    private final List<Variedad> variedades = new VariedadDao().listar();
    private final List<Plantacion> plantaciones = new PlantacionDao().listar();

    private final ComboBox<Integer> selectorAnio = new ComboBox<>();
    private final ComboBox<String> selectorAmbito = new ComboBox<>();
    /** Id de la finca de cada opción del selector de ámbito. La posición 0 es null = toda la explotación. */
    private final List<Long> idsAmbito = new ArrayList<>();
    private final GridPane tabla = new GridPane();

    public void mostrar() {
        // ---- Selector de año: del actual hacia atrás, más los años que ya tengan datos
        TreeSet<Integer> anios = new TreeSet<>(java.util.Comparator.reverseOrder());
        int actual = Year.now().getValue();
        for (int a = actual; a >= actual - 20; a--) {
            anios.add(a);
        }
        for (ProduccionAnual p : dao.listar()) {
            anios.add(p.anio());
        }
        selectorAnio.getItems().addAll(anios);
        selectorAnio.setValue(actual);

        // ---- Selector de ámbito
        idsAmbito.add(null);
        selectorAmbito.getItems().add("Toda la explotación");
        for (Plantacion p : plantaciones) {
            idsAmbito.add(p.id());
            selectorAmbito.getItems().add(p.nombre());
        }
        selectorAmbito.getSelectionModel().select(0);

        // Al cambiar año o ámbito, se vuelve a dibujar la tabla
        selectorAnio.valueProperty().addListener((obs, antes, ahora) -> cargarTabla());
        selectorAmbito.valueProperty().addListener((obs, antes, ahora) -> cargarTabla());

        HBox selectores = new HBox(12, new Label("Año"), selectorAnio, new Label("Ámbito"), selectorAmbito);
        selectores.setAlignment(Pos.CENTER_LEFT);

        Label nota = new Label("«Toda la explotación» es lo habitual cuando vendes una variedad entera. "
                + "Si además anotas kilos por finca, en las estadísticas globales manda el total de la explotación. "
                + "Los cambios se guardan al salir de cada casilla.");
        nota.setWrapText(true);
        nota.setMaxWidth(520);
        nota.getStyleClass().add("subtitulo");

        tabla.setHgap(12);
        tabla.setVgap(10);
        ScrollPane scroll = new ScrollPane(tabla);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(300);
        cargarTabla();

        VBox contenido = new VBox(16, selectores, nota, scroll);
        contenido.setPadding(new Insets(20));

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Registrar kilos");
        dialogo.getDialogPane().getStylesheets().add(
                getClass().getResource("/estilos.css").toExternalForm());
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.showAndWait();
    }

    private void cargarTabla() {
        tabla.getChildren().clear();
        Integer anio = selectorAnio.getValue();
        int posicion = selectorAmbito.getSelectionModel().getSelectedIndex();
        if (anio == null || posicion < 0) {
            return;
        }
        Long ambito = idsAmbito.get(posicion);

        if (variedades.isEmpty()) {
            tabla.add(new Label("Primero crea variedades (botón «Variedades»)."), 0, 0);
            return;
        }

        List<ProduccionAnual> existentes = dao.listar();

        tabla.addRow(0, encabezado("Variedad"), encabezado("Estimado (kg)"), encabezado("Real (kg)"));
        int fila = 1;
        for (Variedad v : variedades) {
            ProduccionAnual actual = buscar(existentes, anio, v.id(), ambito);
            Double estimadoInicial = actual == null ? null : actual.kilosEstimados();
            Double realInicial = actual == null ? null : actual.kilosReales();

            Label nombre = new Label(v.nombre(), new Circle(5, Color.web(v.color())));
            TextField estimado = campoKilos(estimadoInicial,
                    kg -> dao.guardarEstimado(anio, v.id(), ambito, kg));
            TextField real = campoKilos(realInicial,
                    kg -> dao.guardarReal(anio, v.id(), ambito, kg));
            tabla.addRow(fila++, nombre, estimado, real);
        }
    }

    private static ProduccionAnual buscar(List<ProduccionAnual> lista, int anio, long variedadId, Long ambito) {
        for (ProduccionAnual p : lista) {
            if (p.anio() == anio && p.variedadId() == variedadId && Objects.equals(p.plantacionId(), ambito)) {
                return p;
            }
        }
        return null;
    }

    private static Label encabezado(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("filtro-titulo");
        return l;
    }

    /** Casilla de kilos que guarda al pulsar Intro o al perder el foco, solo si el valor ha cambiado. */
    private static TextField campoKilos(Double inicial, Consumer<Double> alGuardar) {
        String[] mostrado = { inicial == null ? "" : String.format("%.1f", inicial) };
        TextField campo = new TextField(mostrado[0]);
        campo.setPrefWidth(130);
        campo.setPromptText("kg");

        Runnable guardar = () -> {
            String texto = campo.getText().trim();
            if (texto.equals(mostrado[0])) {
                return;   // sin cambios: no tocamos la base de datos
            }
            Double valor = null;
            if (!texto.isEmpty()) {
                try {
                    valor = Double.parseDouble(texto.replace(',', '.'));
                } catch (NumberFormatException e) {
                    valor = -1.0;
                }
                if (valor < 0 || !Double.isFinite(valor)) {
                    campo.setText(mostrado[0]);   // texto no válido: volvemos al valor anterior
                    return;
                }
            }
            alGuardar.accept(valor);
            mostrado[0] = valor == null ? "" : String.format("%.1f", valor);
            campo.setText(mostrado[0]);
        };

        campo.setOnAction(e -> guardar.run());
        campo.focusedProperty().addListener((obs, antes, ahora) -> {
            if (!ahora) {
                guardar.run();
            }
        });
        return campo;
    }
}