package com.example.plantaciones.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/** Contorno dibujado en el mapa de cada finca: vértices como texto "lat,lng;lat,lng;...". */
public class ContornoDao {

    /** Crea el contorno o, si la finca ya tenía uno, lo sustituye. */
    public void guardar(long plantacionId, String puntos) {
        String sql = """
                INSERT INTO contorno (plantacion_id, puntos) VALUES (?, ?)
                ON CONFLICT(plantacion_id) DO UPDATE SET puntos = excluded.puntos""";
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, plantacionId);
            ps.setString(2, puntos);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatosException("No se pudo guardar el contorno", e);
        }
    }

    /** Todos los contornos, por id de finca. */
    public Map<Long, String> listar() {
        Map<Long, String> mapa = new HashMap<>();
        try (Connection c = Database.conectar();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT plantacion_id, puntos FROM contorno")) {
            while (rs.next()) {
                mapa.put(rs.getLong("plantacion_id"), rs.getString("puntos"));
            }
            return mapa;
        } catch (SQLException e) {
            throw new DatosException("No se pudo leer los contornos", e);
        }
    }

    public void borrar(long plantacionId) {
        try (Connection c = Database.conectar();
             PreparedStatement ps = c.prepareStatement("DELETE FROM contorno WHERE plantacion_id = ?")) {
            ps.setLong(1, plantacionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatosException("No se pudo borrar el contorno", e);
        }
    }
}