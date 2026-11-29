package com.example.plantaciones.ui;

import com.example.plantaciones.db.EstadisticasDao;
import com.example.plantaciones.db.EstadisticasDao.Filtro;
import com.example.plantaciones.db.EstadisticasDao.KilosAnio;
import com.example.plantaciones.db.EstadisticasDao.ResumenArboles;
import com.example.plantaciones.db.EstadisticasDao.ResumenKilos;
import com.example.plantaciones.db.PlantacionDao;
import com.example.plantaciones.db.VariedadDao;
import com.example.plantaciones.model.Plantacion;
import com.example.plantaciones.model.Variedad;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.collections.FXCollections;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EstadisticasView extends BorderPane {

    private static final Color VERDE = Color.web("#3F7A3A");
    private static final Color PISTA = Color.web("#C9CFC4");

    private final EstadisticasDao estadisticas = new EstadisticasDao();
    private final PlantacionDao plantacionDao = new PlantacionDao();
    private final VariedadDao variedadDao = new VariedadDao();
    private final List<Variedad> variedades = variedadDao.listar();

    private final ToggleGroup grupoFincas = new ToggleGroup();
    private final ToggleGroup grupoVariedades = new ToggleGroup();
    private final ComboBox<String> selectorAnio = new ComboBox<>();

    private final Label subtitulo = new Label();
    private final VBox contenido = new VBox(16);

    /** Mientras es true, los cambios de los filtros no recalculan nada (evita cálculos repetidos). */
    private boolean cargando = true;

    public EstadisticasView() {
        setLeft(crearPanelFiltros());

        Label titulo = new Label("Resumen general");
        titulo.getStyleClass().add("titulo-pantalla");
        subtitulo.getStyleClass().add("subtitulo");
        VBox titulos = new VBox(4, titulo, subtitulo);
        titulos.setUserData("titulos");

        contenido.setPadding(new Insets(28, 32, 28, 32));
        Button registrar = new Button("Registrar kilos");
        registrar.getStyleClass().add("primario");
        registrar.setOnAction(e -> registrarKilos());
        Region separador = new Region();
        HBox.setHgrow(separador, Priority.ALWAYS);
        HBox cabecera = new HBox(titulos, separador, registrar);
        cabecera.setAlignment(Pos.BOTTOM_LEFT);
        contenido.getChildren().add(cabecera);
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        setCenter(scroll);

        cargando = false;
        actualizar();
    }

    // ------------------------------------------------------------ panel de filtros

    private VBox crearPanelFiltros() {
        Label cabecera = new Label("Filtros");
        cabecera.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        Button restablecer = new Button("Restablecer");
        restablecer.setOnAction(e -> restablecer());
        Region hueco = new Region();
        HBox.setHgrow(hueco, Priority.ALWAYS);
        HBox fila = new HBox(cabecera, hueco, restablecer);
        fila.setAlignment(Pos.CENTER_LEFT);

        // Finca: botones de radio (solo una a la vez)
        VBox fincas = new VBox(10, seccion("Finca"), radio("Todas las fincas", null));
        for (Plantacion p : plantacionDao.listar()) {
            fincas.getChildren().add(radio(p.nombre(), p.id()));
        }
        grupoFincas.getToggles().get(0).setSelected(true);
        sinDeseleccionar(grupoFincas);

        // Variedad: chips (también de selección única)
        FlowPane chips = new FlowPane(8, 8);
        chips.getChildren().add(chip("Todas", null));
        for (Variedad v : variedades) {
            chips.getChildren().add(chip(v.nombre(), v));
        }
        grupoVariedades.getToggles().get(0).setSelected(true);
        sinDeseleccionar(grupoVariedades);
        VBox bloqueVariedades = new VBox(10, seccion("Variedad"), chips);

        // Año
        cargarAnios(null);
        selectorAnio.setMaxWidth(Double.MAX_VALUE);
        selectorAnio.valueProperty().addListener((obs, antes, ahora) -> {
            if (!cargando) {
                actualizar();
            }
        });
        Label nota = new Label("El año solo afecta a los kilos; el estado de los árboles es el actual.");
        nota.setWrapText(true);
        nota.getStyleClass().add("subtitulo");
        VBox bloqueAnio = new VBox(10, seccion("Año de cosecha"), selectorAnio, nota);

        VBox panel = new VBox(26, fila, fincas, bloqueVariedades, bloqueAnio);
        panel.getStyleClass().add("panel-filtros");
        panel.setPadding(new Insets(24, 22, 24, 22));
        panel.setPrefWidth(280);
        panel.setMinWidth(280);
        panel.setMaxWidth(280);
        return panel;
    }

    private Label seccion(String texto) {
        Label l = new Label(texto.toUpperCase());
        l.getStyleClass().add("filtro-titulo");
        return l;
    }

    private RadioButton radio(String texto, Long plantacionId) {
        RadioButton rb = new RadioButton(texto);
        rb.setToggleGroup(grupoFincas);
        rb.setUserData(plantacionId);   // guardamos el id dentro del botón (null = todas)
        return rb;
    }

    private ToggleButton chip(String texto, Variedad variedad) {
        ToggleButton b = variedad == null
                ? new ToggleButton(texto)
                : new ToggleButton(texto, new Circle(5, Color.web(variedad.color())));
        b.getStyleClass().add("chip");
        b.setToggleGroup(grupoVariedades);
        b.setUserData(variedad);
        return b;
    }

    /** Un grupo de selección única nunca debe quedarse sin nada marcado. */
    private void sinDeseleccionar(ToggleGroup grupo) {
        grupo.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                if (antes != null) {
                    antes.setSelected(true);
                }
            } else if (!cargando) {
                actualizar();
            }
        });
    }

    private void restablecer() {
        cargando = true;
        grupoFincas.getToggles().get(0).setSelected(true);
        grupoVariedades.getToggles().get(0).setSelected(true);
        selectorAnio.getSelectionModel().select(selectorAnio.getItems().size() > 1 ? 1 : 0);
        cargando = false;
        actualizar();
    }

    private Long fincaElegida() {
        Toggle t = grupoFincas.getSelectedToggle();
        return t == null ? null : (Long) t.getUserData();
    }

    private Variedad variedadElegida() {
        Toggle t = grupoVariedades.getSelectedToggle();
        return t == null ? null : (Variedad) t.getUserData();
    }

    private Integer anioElegido() {
        String texto = selectorAnio.getValue();
        if (texto == null || selectorAnio.getSelectionModel().getSelectedIndex() <= 0) {
            return null;
        }
        return Integer.valueOf(texto);
    }

    // ------------------------------------------------------------------ cálculo

    private void actualizar() {
        Long finca = fincaElegida();
        Variedad variedad = variedadElegida();
        Long variedadId = variedad == null ? null : variedad.id();
        Integer anio = anioElegido();

        ResumenArboles arboles = estadisticas.arboles(new Filtro(finca, variedadId, null));
        ResumenKilos kilos = estadisticas.kilos(new Filtro(finca, variedadId, anio));
        ResumenKilos kilosTodosLosAnios = estadisticas.kilos(new Filtro(finca, variedadId, null));

        String textoFinca = ((RadioButton) grupoFincas.getSelectedToggle()).getText();
        String textoVariedad = variedad == null ? "Todas las variedades" : variedad.nombre();
        String textoAnio = anio == null ? "Todos los años" : "Cosecha " + anio;
        subtitulo.setText(textoFinca + " · " + textoVariedad + " · " + textoAnio);

        // Indicadores
        GridPane indicadores = rejilla(12, 20, 20, 20, 20, 20);
        indicadores.add(kpi("Manzanos", String.format("%,d", arboles.vivos()),
                arboles.muertos() > 0 ? arboles.muertos() + " muertos aparte" : "vivos"), 0, 0);
        indicadores.add(kpi("Recogido", String.format("%.0f %%", arboles.porcentajeRecogido()),
                String.format("%,d de %,d", arboles.recogidos(), arboles.vivos())), 1, 0);
        indicadores.add(kpi("Kilos reales", kg(kilos.totalReales()),
                kilos.totalEstimados() > 0
                        ? String.format("%.0f %% de lo estimado", 100 * kilos.totalReales() / kilos.totalEstimados())
                        : "sin estimado"), 2, 0);
        indicadores.add(kpi("Kilos estimados", kg(kilos.totalEstimados()), textoAnio), 3, 0);
        indicadores.add(kpi("Edad media",
                arboles.edadMedia() == null ? "—" : String.format("%.1f años", arboles.edadMedia()),
                arboles.edadMinima() == null
                        ? "sin fechas de plantación"
                        : String.format("de %.0f a %.0f años", arboles.edadMinima(), arboles.edadMaxima())), 4, 0);

        // Gráficos
        GridPane graficos = rejilla(16, 55, 45);
        graficos.setVgap(16);
        graficos.add(tarjeta("Kilos por año · miles de kg", graficoKilosAnio(kilosTodosLosAnios.porAnio())), 0, 0);
        graficos.add(tarjeta("Estado de recolección", bloqueRecoleccion(arboles, finca, variedad)), 1, 0);
        graficos.add(tarjeta("Kilos por variedad · miles de kg", graficoKilosVariedad(finca, variedad, anio)), 0, 1);
        graficos.add(tarjeta("Árboles plantados por año", graficoPlantados(arboles.plantadosPorAnio())), 1, 1);
        graficos.add(tarjetaFincas(variedadId, anio), 0, 2, 2, 1);


        // Dejamos solo el bloque de títulos (el primero) y añadimos lo nuevo
        contenido.getChildren().remove(1, contenido.getChildren().size());
        contenido.getChildren().addAll(indicadores, graficos);
    }

    // ---------------------------------------------------------------- componentes

    private GridPane rejilla(double hueco, double... porcentajes) {
        GridPane g = new GridPane();
        g.setHgap(hueco);
        for (double p : porcentajes) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(p);
            g.getColumnConstraints().add(c);
        }
        return g;
    }

    private VBox kpi(String titulo, String valor, String nota) {
        Label t = new Label(titulo);
        t.getStyleClass().add("subtitulo");
        Label v = new Label(valor);
        v.getStyleClass().add("kpi-valor");
        Label n = new Label(nota);
        n.getStyleClass().add("subtitulo");
        VBox caja = new VBox(4, t, v, n);
        caja.getStyleClass().add("tarjeta");
        caja.setPadding(new Insets(14, 16, 14, 16));
        caja.setMaxWidth(Double.MAX_VALUE);
        return caja;
    }

    private VBox tarjeta(String titulo, Node cuerpo) {
        Label t = new Label(titulo);
        t.getStyleClass().add("titulo-grafico");
        VBox caja = new VBox(10, t, cuerpo);
        caja.getStyleClass().add("tarjeta");
        caja.setPadding(new Insets(18, 20, 18, 20));
        caja.setMaxWidth(Double.MAX_VALUE);
        return caja;
    }

    private Node vacio(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("subtitulo");
        l.setMinHeight(120);
        return l;
    }

    private static String kg(double valor) {
        return valor == 0 ? "—" : String.format("%,.0f kg", valor);
    }

    private List<Variedad> variedadesVisibles(Variedad elegida) {
        List<Variedad> lista = new ArrayList<>();
        for (Variedad v : variedades) {
            if (elegida == null || Long.valueOf(elegida.id()).equals(v.id())) {
                lista.add(v);
            }
        }
        return lista;
    }

    // -------------------------------------------------------------------- gráficos

    private BarChart<String, Number> barras() {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setMinorTickVisible(false);
        y.setAnimated(false);
        BarChart<String, Number> g = new BarChart<>(x, y);
        g.setAnimated(false);
        g.setVerticalGridLinesVisible(false);
        g.setCategoryGap(18);
        g.setBarGap(3);
        g.setPrefHeight(190);
        g.setMinHeight(190);
        return g;
    }

    private Node graficoKilosAnio(List<KilosAnio> datos) {
        if (datos.isEmpty()) {
            return vacio("Todavía no hay kilos registrados.");
        }
        BarChart<String, Number> g = barras();
        XYChart.Series<String, Number> estimado = new XYChart.Series<>();
        estimado.setName("Estimado");
        XYChart.Series<String, Number> real = new XYChart.Series<>();
        real.setName("Real");
        List<String> anios = new ArrayList<>();
        for (KilosAnio k : datos) {
            String anio = String.valueOf(k.anio());
            anios.add(anio);
            if (k.estimados() != null) {
                estimado.getData().add(new XYChart.Data<String, Number>(anio, k.estimados() / 1000.0));
            }
            if (k.reales() != null) {
                real.getData().add(new XYChart.Data<String, Number>(anio, k.reales() / 1000.0));
            }
        }
        // Orden de las categorías fijado a mano: el de la lista, que ya viene de menor a mayor año
        ((CategoryAxis) g.getXAxis()).setCategories(FXCollections.observableArrayList(anios));
        g.getData().add(estimado);
        g.getData().add(real);
        return g;
    }

    private Node graficoKilosVariedad(Long finca, Variedad elegida, Integer anio) {
        XYChart.Series<Number, String> estimado = new XYChart.Series<>();
        estimado.setName("Estimado");
        XYChart.Series<Number, String> real = new XYChart.Series<>();
        real.setName("Real");
        int cuantas = 0;
        for (Variedad v : variedadesVisibles(elegida)) {
            ResumenKilos k = estadisticas.kilos(new Filtro(finca, v.id(), anio));
            if (k.totalEstimados() == 0 && k.totalReales() == 0) {
                continue;
            }
            estimado.getData().add(new XYChart.Data<Number, String>(k.totalEstimados() / 1000.0, v.nombre()));
            real.getData().add(new XYChart.Data<Number, String>(k.totalReales() / 1000.0, v.nombre()));
            cuantas++;
        }
        if (cuantas == 0) {
            return vacio("Sin kilos para esta selección.");
        }
        NumberAxis valores = new NumberAxis();
        valores.setMinorTickVisible(false);
        valores.setAnimated(false);
        BarChart<Number, String> g = new BarChart<>(valores, new CategoryAxis());
        g.setAnimated(false);
        g.setHorizontalGridLinesVisible(false);
        g.setCategoryGap(14);
        g.setBarGap(3);
        double alto = Math.max(190, 56.0 * cuantas + 60);
        g.setPrefHeight(alto);
        g.setMinHeight(alto);
        g.getData().add(estimado);
        g.getData().add(real);
        return g;
    }

    private Node graficoPlantados(Map<Integer, Integer> plantadosPorAnio) {
        if (plantadosPorAnio.isEmpty()) {
            return vacio("Ningún árbol tiene fecha de plantación.");
        }
        BarChart<String, Number> g = barras();
        g.getStyleClass().add("grafico-arboles");
        g.setLegendVisible(false);
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        for (Map.Entry<Integer, Integer> e : plantadosPorAnio.entrySet()) {
            serie.getData().add(new XYChart.Data<String, Number>(String.valueOf(e.getKey()), e.getValue()));
        }
        ((CategoryAxis) g.getXAxis()).setCategories(FXCollections.observableArrayList(
                plantadosPorAnio.keySet().stream().map(String::valueOf).toList()));
        g.getData().add(serie);
        return g;
    }

    // ---------------------------------------------------------- recolección (anillo)

    private Node bloqueRecoleccion(ResumenArboles arboles, Long finca, Variedad elegida) {
        double fraccion = arboles.vivos() == 0 ? 0 : (double) arboles.recogidos() / arboles.vivos();

        VBox porVariedad = new VBox(12);
        for (Variedad v : variedadesVisibles(elegida)) {
            ResumenArboles a = estadisticas.arboles(new Filtro(finca, v.id(), null));
            if (a.vivos() == 0) {
                continue;
            }
            Label nombre = new Label(v.nombre(), new Circle(4.5, Color.web(v.color())));
            Label pct = new Label(String.format("%.0f %%", a.porcentajeRecogido()));
            pct.setStyle("-fx-font-weight: bold;");
            Region hueco = new Region();
            HBox.setHgrow(hueco, Priority.ALWAYS);
            ProgressBar barra = new ProgressBar(a.porcentajeRecogido() / 100.0);
            barra.setMaxWidth(Double.MAX_VALUE);
            barra.setMinHeight(5);
            barra.setPrefHeight(5);
            porVariedad.getChildren().add(new VBox(5, new HBox(nombre, hueco, pct), barra));
        }
        if (porVariedad.getChildren().isEmpty()) {
            porVariedad.getChildren().add(vacio("Sin árboles para esta selección."));
        }
        HBox.setHgrow(porVariedad, Priority.ALWAYS);

        HBox fila = new HBox(24, anillo(fraccion), porVariedad);
        fila.setAlignment(Pos.CENTER_LEFT);

        VBox bloque = new VBox(10, fila);
        if (arboles.muertos() > 0) {
            Label nota = new Label(arboles.muertos() + " árboles muertos, fuera del porcentaje");
            nota.getStyleClass().add("subtitulo");
            bloque.getChildren().add(nota);
        }
        return bloque;
    }

    /** Anillo dibujado con un círculo (la pista) y un arco encima (la parte recogida). */
    private Node anillo(double fraccion) {
        double tam = 140;
        double centro = tam / 2;
        double radio = 52;

        Circle pista = new Circle(centro, centro, radio);
        pista.setFill(null);
        pista.setStroke(PISTA);
        pista.setStrokeWidth(16);

        // Arc(centroX, centroY, radioX, radioY, anguloInicial, longitud)
        // 90° = arriba; una longitud negativa avanza en el sentido de las agujas del reloj.
        Arc arco = new Arc(centro, centro, radio, radio, 90, -360 * fraccion);
        arco.setType(ArcType.OPEN);
        arco.setFill(null);
        arco.setStroke(VERDE);
        arco.setStrokeWidth(16);
        arco.setStrokeLineCap(StrokeLineCap.BUTT);   // por defecto sería SQUARE y alargaría los extremos

        Pane dibujo = new Pane(pista, arco);
        dibujo.setPrefSize(tam, tam);
        dibujo.setMinSize(tam, tam);
        dibujo.setMaxSize(tam, tam);

        Label porcentaje = new Label(String.format("%.0f %%", fraccion * 100));
        porcentaje.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        Label texto = new Label("recogido");
        texto.getStyleClass().add("subtitulo");
        VBox centroTexto = new VBox(0, porcentaje, texto);
        centroTexto.setAlignment(Pos.CENTER);

        return new StackPane(dibujo, centroTexto);


    }
    /** Rellena el selector de año con los años que tienen datos; intenta conservar el elegido. */
    private void cargarAnios(String conservar) {
        selectorAnio.getItems().clear();
        selectorAnio.getItems().add("Todos los años");
        for (int a : estadisticas.aniosConDatos()) {
            selectorAnio.getItems().add(String.valueOf(a));
        }
        if (conservar != null && selectorAnio.getItems().contains(conservar)) {
            selectorAnio.setValue(conservar);
        } else {
            selectorAnio.getSelectionModel().select(selectorAnio.getItems().size() > 1 ? 1 : 0);
        }
    }

    private void registrarKilos() {
        new KilosAnualesDialog().mostrar();   // showAndWait: el código sigue cuando se cierra la ventana
        String conservar = selectorAnio.getValue();
        cargando = true;                      // evitamos recalcular varias veces mientras se rehace el selector
        cargarAnios(conservar);
        cargando = false;
        actualizar();
    }

    private boolean porHectarea = false;

    private VBox tarjetaFincas(Long variedadId, Integer anio) {
        // Interruptor Total / Por hectárea (selección única, igual que los chips de los filtros)
        ToggleGroup modo = new ToggleGroup();
        ToggleButton total = new ToggleButton("Total");
        ToggleButton porHa = new ToggleButton("Por hectárea");
        for (ToggleButton b : new ToggleButton[] { total, porHa }) {
            b.getStyleClass().add("chip");
            b.setToggleGroup(modo);
        }
        (porHectarea ? porHa : total).setSelected(true);   // se marca ANTES de añadir el listener
        modo.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);
            } else {
                porHectarea = (ahora == porHa);
                actualizar();
            }
        });

        // Datos: una barra de estimado y otra de real por finca
        XYChart.Series<Number, String> estimado = new XYChart.Series<>();
        estimado.setName("Estimado");
        XYChart.Series<Number, String> real = new XYChart.Series<>();
        real.setName("Real");
        boolean sinAsignar = false;
        int cuantas = 0;
        for (Plantacion p : plantacionDao.listar()) {
            ResumenKilos k = estadisticas.kilos(new Filtro(p.id(), variedadId, anio));
            sinAsignar |= k.hayTotalesSinAsignar();
            if (k.totalEstimados() == 0 && k.totalReales() == 0) {
                continue;
            }
            // Total: miles de kg. Por hectárea: kg entre las hectáreas de la finca.
            double divisor = porHectarea ? p.hectareas() : 1000.0;
            estimado.getData().add(new XYChart.Data<Number, String>(k.totalEstimados() / divisor, p.nombre()));
            real.getData().add(new XYChart.Data<Number, String>(k.totalReales() / divisor, p.nombre()));
            cuantas++;
        }

        Node cuerpo;
        if (cuantas == 0) {
            cuerpo = vacio("Sin kilos por finca para esta selección.");
        } else {
            NumberAxis valores = new NumberAxis();
            valores.setMinorTickVisible(false);
            valores.setAnimated(false);
            BarChart<Number, String> g = new BarChart<>(valores, new CategoryAxis());
            g.setAnimated(false);
            g.setHorizontalGridLinesVisible(false);
            g.setCategoryGap(14);
            g.setBarGap(3);
            double alto = Math.max(190, 56.0 * cuantas + 60);
            g.setPrefHeight(alto);
            g.setMinHeight(alto);
            g.getData().add(estimado);
            g.getData().add(real);
            cuerpo = g;
        }

        Label titulo = new Label(porHectarea ? "Kilos por hectárea · kg/ha" : "Kilos por finca · miles de kg");
        titulo.getStyleClass().add("titulo-grafico");
        Region hueco = new Region();
        HBox.setHgrow(hueco, Priority.ALWAYS);
        HBox cabecera = new HBox(8, titulo, hueco, total, porHa);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        String texto = "Compara todas las fincas; respeta la variedad y el año elegidos.";
        if (sinAsignar) {
            texto += " Hay totales de toda la explotación que no se pueden repartir entre fincas.";
        }
        Label nota = new Label(texto);
        nota.setWrapText(true);
        nota.getStyleClass().add("subtitulo");

        VBox caja = new VBox(10, cabecera, cuerpo, nota);
        caja.getStyleClass().add("tarjeta");
        caja.setPadding(new Insets(18, 20, 18, 20));
        caja.setMaxWidth(Double.MAX_VALUE);
        return caja;
    }
}