# Gestor de plantaciones 🍎

Aplicación de escritorio para **gestionar fincas de manzanos**: dibuja cada finca sobre el mapa, organízala en filas, tramos y árboles, anota qué variedad hay en cada sitio, marca la cosecha y consulta estadísticas de producción por finca, variedad y año.

Proyecto personal desarrollado como parte de mi portfolio (ciclo DAM).

<!-- Sustituye las rutas por tus capturas. Súbelas a una carpeta /docs del repo -->
## Capturas

| Inicio | Mapa | Estadísticas |
|---|---|---|
| ![Inicio](docs/inicio.png) | ![Mapa](docs/mapa.png) | ![Estadísticas](docs/estadisticas.png) |

| Detalle de una finca |
|---|
| ![Detalle](docs/detalle.png) |

## Funcionalidades

- **Fincas en tarjetas**, cada una con nombre y descripción editables (doble clic), foto propia (icono por defecto), superficie, número de manzanos y porcentaje recogido.
- **Mapa con OpenStreetMap**: dibuja el contorno de cada finca sobre su ubicación real. La superficie en hectáreas se calcula a partir del dibujo y se pueden editar los vértices después. Incluye buscador de municipios y lugares.
- **Estructura realista**: una finca tiene filas; cada fila se divide en **tramos** (distinta variedad, árboles muertos o plantaciones de otra fecha); cada tramo contiene sus árboles, dibujados como círculos.
- **Variedades como etiquetas reutilizables**, con color y periodo de maduración. La app avisa si una variedad está en temporada, aún no madura o fuera de plazo.
- **Estado de cada árbol**: pendiente, recogido o muerto. Se marca de uno en uno o por tramos completos.
- **Fechas de plantación heredadas**: se pueden indicar en el árbol, el tramo, la fila o la finca (como fecha o como edad), y cada nivel hereda del superior si no tiene la suya.
- **Producción en kilos**, estimada y real, por tramo y año, con opción de calcular el estimado a partir de una media de kg por árbol. También se pueden registrar **totales anuales por variedad** (lo habitual cuando se vende una variedad entera), para la explotación completa o por finca.
- **Pantalla de estadísticas** con filtros combinables por finca, variedad y año:
  - Indicadores: manzanos, porcentaje recogido, kilos reales y estimados, edad media.
  - Kilos por año, estado de recolección por variedad, kilos por variedad y árboles plantados por año.
  - Comparativa de kilos entre fincas, en total o por hectárea.
- **Datos locales** en una base de datos SQLite. Solo el mapa necesita conexión.

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje | Java 17+ (records, `switch` con flechas, bloques de texto) |
| Interfaz | JavaFX 21 (layouts, `BarChart`, hojas de estilo CSS) |
| Mapa | Leaflet + Leaflet.draw dentro de un `WebView`, con puente Java ↔ JavaScript |
| Persistencia | SQLite con JDBC (`PreparedStatement`, transacciones, claves foráneas) |
| Construcción | Maven |
| Tests | JUnit 5 |

## Estructura del proyecto

```
src/main
├── java/com/example/plantaciones
│   ├── Launcher.java, App.java   # Arranque y navegación entre pantallas
│   ├── model                     # Records del dominio y enumerados
│   ├── db                        # Base de datos, DAOs y consultas de estadísticas
│   └── ui                        # Pantallas, componentes y diálogos de JavaFX
└── resources
    ├── estilos.css               # Hoja de estilos única (paleta y componentes)
    └── mapa/mapa.html            # Página de Leaflet que se carga en el WebView
src/test/java/...                 # Tests de la capa de estadísticas
```

**Modelo de datos:** `Plantacion` → `Fila` → `Tramo` → `Arbol`. Cada tramo apunta a una `Variedad`. La producción se guarda por tramo y año (`Produccion`) y, además, como totales anuales por variedad (`ProduccionAnual`). El contorno de cada finca vive en una tabla aparte (`contorno`), de modo que el mapa no afecta al resto del modelo. Las relaciones usan claves foráneas con borrado en cascada.

## Cómo ejecutarlo

Requisitos: **JDK 17 o superior** y **Maven**.

1. Clona el repositorio:
   ```bash
   git clone https://github.com/TU_USUARIO/GestorCultivos.git
   cd GestorCultivos
   ```
2. Ejecuta la aplicación:
   ```bash
   mvn javafx:run
   ```
   También puedes abrir el proyecto en IntelliJ IDEA y ejecutar `Launcher.main()`.
3. Los datos se guardan en `~/.plantaciones/` (la base de datos y las fotos). Para empezar de cero, borra esa carpeta.

Para lanzar los tests:

```bash
mvn test
```

## Decisiones de diseño

- **Una finca, tres niveles.** Modelar tramos dentro de las filas permite representar cosas que pasan de verdad en el campo: una fila con dos variedades, árboles muertos que se replantan o partes plantadas en años distintos.
- **Regla del dato más agregado.** Al sumar kilos, el total anual de una variedad manda sobre la suma de los detalles por tramo, porque en la práctica es el dato más fiable. Los totales de toda la explotación no se reparten entre fincas, y la pantalla lo avisa cuando se da el caso.
- **Árboles muertos aparte.** No cuentan para el porcentaje recogido ni para las medias de edad.
- **Consultas de estadísticas con tests.** La lógica de filtros y kilos vive en `EstadisticasDao` y está cubierta con tests contra una base de datos temporal.
- **Interfaz coherente.** Una única hoja de estilos con paleta propia, sin estilos sueltos en el código, y una estructura fija (cabecera con tres secciones) para toda la app.

## Qué he aprendido

<!-- Personaliza esta sección con tus propias palabras: es la que más suelen leer los reclutadores -->
- Diseñar un modelo relacional jerárquico y consultarlo con **JDBC** y SQL puro (uniones, agrupaciones, *upserts*).
- Estructurar una aplicación de escritorio con el patrón **DAO** y separar modelo, datos e interfaz.
- Construir interfaces con **JavaFX**: layouts, gráficos, diálogos, estilos CSS y componentes reutilizables.
- Integrar un mapa web en una app de escritorio con un `WebView` y comunicar **Java y JavaScript** en los dos sentidos.
- Probar la lógica de negocio con **JUnit 5** y bases de datos temporales.

## Posibles mejoras

- Dibujar las filas a escala dentro del contorno de cada finca, usando la distancia entre árboles y el ancho de fila.
- Capa de ortofotos (PNOA) y herramienta de medir distancias y superficies en el mapa.
- Estados de cuidados por árbol y por fila: poda, siega, abonado.
- Exportar estadísticas a CSV o PDF.
- Copias de seguridad de la base de datos.

## Créditos

- Mapa y buscador: © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright), con [Leaflet](https://leafletjs.com) y [Leaflet.draw](https://github.com/Leaflet/Leaflet.draw). La app usa los servidores públicos de teselas y de búsqueda de OpenStreetMap con una identificación propia y a nivel de uso personal; para un uso intensivo habría que usar un proveedor propio, según su [política de uso](https://operations.osmfoundation.org/policies/tiles/).

## Autor

**[Tu nombre]** — Estudiante de DAM · [LinkedIn](https://www.linkedin.com/in/TU_PERFIL) · [GitHub](https://github.com/TU_USUARIO)
