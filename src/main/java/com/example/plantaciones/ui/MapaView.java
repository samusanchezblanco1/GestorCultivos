package com.example.plantaciones.ui;

import com.example.plantaciones.db.ContornoDao;
import com.example.plantaciones.db.PlantacionDao;
import com.example.plantaciones.model.Plantacion;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import netscape.javascript.JSException;
import netscape.javascript.JSObject;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** Mapa de OpenStreetMap (Leaflet en un WebView) con panel lateral, buscador y herramientas propias. */
public class MapaView extends StackPane {

    private final WebView vista = new WebView();
    private final WebEngine motor = vista.getEngine();
    private final Label estado = new Label("Cargando mapa…");

    private final PlantacionDao plantaciones = new PlantacionDao();
    private final ContornoDao contornos = new ContornoDao();
    private final Puente puente = new Puente();   // referencia fuerte, para que no se lo lleve el recolector

    private final ToggleGroup modos = new ToggleGroup();
    private boolean ignorarCambioDeModo = false;

    private final PanelFinca panel;
    private Long seleccionada = null;

    public MapaView(Consumer<Plantacion> alAbrirDetalle) {
        panel = new PanelFinca(this::alGuardarPanel, alAbrirDetalle, this::cerrarPanel);

        motor.setUserAgent("GestorCultivos/1.0 (proyecto personal de portfolio)");
        motor.getLoadWorker().stateProperty().addListener((obs, antes, ahora) -> {
            if (ahora == Worker.State.SUCCEEDED) {
                ventana().setMember("puente", puente);
                recargar(true);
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

        vista.widthProperty().addListener((obs, antes, ahora) -> reajustar());
        vista.heightProperty().addListener((obs, antes, ahora) -> reajustar());

        // ---- Buscador (arriba a la derecha)
        TextField campoBusqueda = new TextField();
        campoBusqueda.setPromptText("Buscar municipio o lugar");
        campoBusqueda.setPrefWidth(260);
        campoBusqueda.setOnAction(e -> buscar(campoBusqueda.getText()));
        HBox buscador = new HBox(10, Iconos.trazo(Iconos.LUPA, 18, Color.web("#5C675C")), campoBusqueda);
        buscador.setAlignment(Pos.CENTER_LEFT);
        buscador.getStyleClass().add("buscador-mapa");
        buscador.setPrefHeight(44);
        buscador.setMinHeight(44);
        buscador.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StackPane.setAlignment(buscador, Pos.TOP_RIGHT);
        StackPane.setMargin(buscador, new Insets(16, 20, 0, 0));

        // ---- Herramientas (abajo a la derecha)
        VBox dibujo = new VBox(
                herramienta(Iconos.POLIGONO, "Dibujar nueva finca", "dibujar", Color.web("#1F2A1F")),
                new Separator(),
                herramienta(Iconos.LAPIZ, "Editar contornos", "editar", Color.web("#1F2A1F")),
                new Separator(),
                herramienta(Iconos.PAPELERA, "Quitar contorno", "borrar", Color.web("#9A3B32")));
        dibujo.getStyleClass().add("barra-herramientas");
        dibujo.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        VBox zoom = new VBox(
                boton(Iconos.MAS, "Acercar", () -> motor.executeScript("mapa.zoomIn()")),
                new Separator(),
                boton(Iconos.MENOS, "Alejar", () -> motor.executeScript("mapa.zoomOut()")));
        zoom.getStyleClass().add("barra-herramientas");
        zoom.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        VBox herramientas = new VBox(12, dibujo, zoom);
        herramientas.setAlignment(Pos.BOTTOM_RIGHT);
        herramientas.setPickOnBounds(false);   // los huecos entre grupos dejan pasar el ratón al mapa
        herramientas.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StackPane.setAlignment(herramientas, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(herramientas, new Insets(0, 20, 44, 0));

        modos.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ignorarCambioDeModo) {
                return;
            }
            String modo = ahora == null ? "ninguno" : (String) ahora.getUserData();
            llamar("modo", modo);
        });

        // ---- Mensajes de estado (abajo, en el centro)
        estado.getStyleClass().add("estado-mapa");
        estado.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        StackPane.setAlignment(estado, Pos.BOTTOM_CENTER);
        StackPane.setMargin(estado, new Insets(0, 0, 14, 0));

        // ---- Panel de la finca (a la izquierda, de arriba abajo)
        StackPane.setAlignment(panel, Pos.TOP_LEFT);
        StackPane.setMargin(panel, new Insets(16));

        getChildren().addAll(vista, panel, buscador, herramientas, estado);
    }

    // ------------------------------------------------------------ construcción de botones

    private ToggleButton herramienta(String ruta, String ayuda, String modo, Color color) {
        ToggleButton b = new ToggleButton();
        b.setGraphic(Iconos.trazo(ruta, 20, color));
        b.getStyleClass().add("boton-herramienta");
        b.setTooltip(new Tooltip(ayuda));
        b.setAccessibleText(ayuda);
        b.setUserData(modo);
        b.setToggleGroup(modos);
        return b;
    }

    private Button boton(String ruta, String ayuda, Runnable accion) {
        Button b = new Button();
        b.setGraphic(Iconos.trazo(ruta, 20, Color.web("#1F2A1F")));
        b.getStyleClass().add("boton-herramienta");
        b.setTooltip(new Tooltip(ayuda));
        b.setAccessibleText(ayuda);
        b.setOnAction(e -> accion.run());
        return b;
    }

    // ------------------------------------------------------------------ puente con JS

    private JSObject ventana() {
        return (JSObject) motor.executeScript("window");
    }

    /** Llama a una función de JavaScript; si el mapa no está cargado, lo dice en la barra de estado. */
    private void llamar(String funcion, Object... argumentos) {
        try {
            ventana().call(funcion, argumentos);
        } catch (JSException e) {
            estado.setText("El mapa no ha cargado del todo (¿sin conexión?).");
        }
    }

    private void reajustar() {
        if (motor.getLoadWorker().getState() == Worker.State.SUCCEEDED) {
            motor.executeScript("if (window.mapa) { mapa.invalidateSize(); }");
        }
    }

    private void buscar(String texto) {
        if (texto != null && !texto.isBlank()) {
            estado.setText("Buscando…");
            llamar("buscarLugar", texto.trim());
        }
    }

    // ----------------------------------------------------------------------- datos

    /** Borra lo que hay en el mapa y vuelve a pintar todas las fincas que tienen contorno. */
    private void recargar(boolean ajustarVista) {
        try {
            JSObject ventana = ventana();
            ventana.call("limpiar");
            Map<Long, String> puntosPorFinca = contornos.listar();
            int pintadas = 0;
            for (Plantacion p : plantaciones.listar()) {
                String puntos = puntosPorFinca.get(p.id());
                if (puntos != null) {
                    ventana.call("cargarFinca", String.valueOf(p.id()), p.nombre(), puntos);
                    pintadas++;
                }
            }
            if (ajustarVista) {
                ventana.call("ajustarVista");
            }
            if (seleccionada != null) {
                ventana.call("resaltar", String.valueOf(seleccionada));
            }
            estado.setText(pintadas == 0
                    ? "Aún no hay fincas dibujadas. Usa el icono del polígono para crear una."
                    : pintadas + (pintadas == 1 ? " finca dibujada" : " fincas dibujadas"));
        } catch (JSException e) {
            estado.setText("El mapa no ha cargado del todo (¿sin conexión?).");
        }
    }

    private Optional<Plantacion> buscarFinca(long id) {
        return plantaciones.listar().stream().filter(p -> p.id() == id).findFirst();
    }

    private void seleccionar(long id) {
        Optional<Plantacion> finca = buscarFinca(id);
        if (finca.isEmpty()) {
            return;
        }
        seleccionada = id;
        panel.mostrar(finca.get());
        llamar("resaltar", String.valueOf(id));
    }

    private void cerrarPanel() {
        seleccionada = null;
        panel.ocultar();
        llamar("resaltar", "");
    }

    private void alGuardarPanel(Plantacion guardada) {
        recargar(false);   // refresca la etiqueta con el nombre nuevo
        estado.setText("«" + guardada.nombre() + "» guardada.");
    }

    private void crearFinca(double hectareas, String puntos) {
        long id = plantaciones.insertar(new Plantacion(0, "Nueva finca", "", null, hectareas));
        contornos.guardar(id, puntos);
        recargar(false);
        seleccionar(id);   // abre el panel con el nombre seleccionado, listo para escribir
    }

    private void actualizarContorno(long id, double hectareas, String puntos) {
        contornos.guardar(id, puntos);
        buscarFinca(id).ifPresent(p -> {
            plantaciones.actualizar(new Plantacion(p.id(), p.nombre(), p.descripcion(), p.rutaFoto(),
                    hectareas, p.fechaPlantacion(), p.distanciaArboles(), p.distanciaBorde()));
            estado.setText(String.format("«%s» actualizada: %.2f ha", p.nombre(), hectareas));
        });
        if (seleccionada != null && seleccionada == id) {
            buscarFinca(id).ifPresent(panel::mostrar);   // el panel enseña la superficie nueva
        }
    }

    /** Los métodos públicos de esta clase se pueden llamar desde JavaScript como puente.metodo(...). */
    public class Puente {

        public void nuevaFinca(double hectareas, String puntos) {
            Platform.runLater(() -> crearFinca(hectareas, puntos));
        }

        public void contornoEditado(String id, double hectareas, String puntos) {
            Platform.runLater(() -> actualizarContorno(Long.parseLong(id), hectareas, puntos));
        }

        public void contornoBorrado(String id) {
            Platform.runLater(() -> {
                contornos.borrar(Long.parseLong(id));
                estado.setText("Contorno eliminado. La finca y sus datos se conservan.");
            });
        }

        public void fincaSeleccionada(String id) {
            Platform.runLater(() -> seleccionar(Long.parseLong(id)));
        }

        /** Un modo de trabajo terminó solo (Esc, polígono cerrado...): soltamos su botón. */
        public void modoTerminado(String modo) {
            Platform.runLater(() -> {
                var marcado = modos.getSelectedToggle();
                if (marcado != null && modo.equals(marcado.getUserData())) {
                    ignorarCambioDeModo = true;
                    modos.selectToggle(null);
                    ignorarCambioDeModo = false;
                }
            });
        }

        public void busqueda(String mensaje) {
            Platform.runLater(() -> estado.setText(mensaje));
        }

        public void registro(String mensaje) {
            System.out.println("[mapa] " + mensaje);
        }
    }
}