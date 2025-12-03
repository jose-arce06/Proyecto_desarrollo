
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:monitorBD.db";

    public DatabaseManager() {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            String createTable = "CREATE TABLE IF NOT EXISTS datos_sensor (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                    "x INTEGER NOT NULL," +
                    "y INTEGER NOT NULL," +
                    "z INTEGER NOT NULL," +
                    "fecha_de_captura TEXT NOT NULL," +
                    "hora_de_captura TEXT NOT NULL)";
            conn.createStatement().execute(createTable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Inserta un registro con fecha y hora separadas
    public void insertarDato(String fecha, String hora, int x, int y, int z) {
        String sql = "INSERT INTO datos_sensor(fecha_de_captura, hora_de_captura, x, y, z) VALUES(?,?,?,?,?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, fecha);
            pstmt.setString(2, hora);
            pstmt.setInt(3, x);
            pstmt.setInt(4, y);
            pstmt.setInt(5, z);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Consulta datos por rango de fechas (incluye hora en el resultado)
    public List<String[]> obtenerDatosPorRango(String fechaInicio, String fechaFin) {
        List<String[]> datos = new ArrayList<>();
        String sql = "SELECT * FROM datos_sensor WHERE fecha_de_captura BETWEEN ? AND ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, fechaInicio);
            pstmt.setString(2, fechaFin);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                datos.add(new String[]{
                        rs.getString("fecha_de_captura") + " " + rs.getString("hora_de_captura"),
                        String.valueOf(rs.getInt("x")),
                        String.valueOf(rs.getInt("y")),
                        String.valueOf(rs.getInt("z"))
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return datos;
    }
}
