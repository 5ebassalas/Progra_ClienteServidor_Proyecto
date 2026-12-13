package servidor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import modelo.Ejercicio;
import modelo.Rutina;
import modelo.TipoEjercicio;
import modelo.Usuario;

/**
 * Guarda y busca usuarios, ejercicios y rutinas (clase GestorDatos del diagrama).
 * Hay UN solo objeto GestorDatos y lo comparten todos los hilos ManejadorCliente,
 * por eso sus métodos públicos son synchronized.
 *
 * [ENTREGA FINAL] Los datos ya no se guardan en archivos de texto, sino en la base
 * de datos "fidness" (sql/01_crear_base_fidness.sql) por medio de JDBC.
 *
 * - Siempre se usa PreparedStatement: los datos viajan separados del SQL,
 *   así un texto como  ' OR '1'='1  no puede cambiar la consulta.
 * - Cada método abre su conexión y la cierra con try-with-resources.
 * - Los errores de la base de datos salen como SQLException; ManejadorCliente
 *   los atrapa y le responde al cliente con un mensaje claro.
 */
public class GestorDatos {

    private static final String COLUMNAS_EJERCICIO = "id, nombre, tipo, descripcion, pasos";

    private final ConexionBD baseDatos;

    public GestorDatos(ConexionBD baseDatos) {
        this.baseDatos = baseDatos;
    }

    /**
     * Se llama al arrancar el servidor para avisar pronto si la base no responde.
     */
    public synchronized boolean verificarConexion() {
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM ejercicios");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            System.out.println("Base de datos conectada: " + rs.getInt(1) + " ejercicios registrados.");
            return true;
        } catch (SQLException ex) {
            System.err.println("No se pudo usar la base de datos (" + baseDatos.getUrl() + "): "
                    + ex.getMessage());
            System.err.println("Revise que MySQL/MariaDB esté encendido y que se haya ejecutado el script SQL.");
            return false;
        }
    }

    // ===================== Usuarios =====================

    /**
     * HU-01. Devuelve el usuario si el nombre y la contraseña coinciden,
     * o null si no coinciden.
     */
    public synchronized Usuario validarLogin(String nombreUsuario, String contrasena) throws SQLException {
        String sql = "SELECT id, nombre_usuario, contrasena, nombre_completo, rol "
                + "FROM usuarios WHERE nombre_usuario = ?";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Usuario u = leerUsuario(rs);
                    if (u.coincideCredenciales(nombreUsuario, contrasena)) {
                        return u;
                    }
                }
                return null;
            }
        }
    }

    // ===================== Ejercicios =====================

    /**
     * HU-02. Registra un ejercicio nuevo y le pone el id que genera la base.
     * Devuelve false si los datos no son válidos.
     * Si el nombre ya existe, la base lanza SQLIntegrityConstraintViolationException.
     */
    public synchronized boolean registrarEjercicio(Ejercicio e) throws SQLException {
        if (e == null || !e.esValido()) {
            return false;
        }
        String sql = "INSERT INTO ejercicios (nombre, tipo, descripcion, pasos) VALUES (?, ?, ?, ?)";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ponerDatos(ps, e);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                e.setId(claves.getInt(1));
            }
            return true;
        }
    }

    /** HU-03. Devuelve todos los ejercicios. */
    public synchronized List<Ejercicio> listarEjercicios() throws SQLException {
        String sql = "SELECT " + COLUMNAS_EJERCICIO + " FROM ejercicios ORDER BY id";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Ejercicio> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(leerEjercicio(rs));
            }
            return lista;
        }
    }

    /** HU-04. Devuelve solo los ejercicios del tipo indicado. */
    public synchronized List<Ejercicio> listarPorTipo(TipoEjercicio tipo) throws SQLException {
        String sql = "SELECT " + COLUMNAS_EJERCICIO + " FROM ejercicios WHERE tipo = ? ORDER BY id";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tipo.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<Ejercicio> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(leerEjercicio(rs));
                }
                return lista;
            }
        }
    }

    /** HU-05 y HU-06. Busca un ejercicio por su id; devuelve null si no existe. */
    public synchronized Ejercicio buscarEjercicio(int id) throws SQLException {
        String sql = "SELECT " + COLUMNAS_EJERCICIO + " FROM ejercicios WHERE id = ?";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? leerEjercicio(rs) : null;
            }
        }
    }

    /**
     * HU-11. Actualiza un ejercicio existente (se busca por su id).
     * Devuelve false si los datos no son válidos o el ejercicio ya no existe.
     */
    public synchronized boolean actualizarEjercicio(Ejercicio e) throws SQLException {
        if (e == null || !e.esValido()) {
            return false;
        }
        String sql = "UPDATE ejercicios SET nombre = ?, tipo = ?, descripcion = ?, pasos = ? WHERE id = ?";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ponerDatos(ps, e);
            ps.setInt(5, e.getId());
            return ps.executeUpdate() == 1;
        }
    }

    /** HU-12. Cuántas rutinas usan un ejercicio (si son más de 0, no se puede eliminar). */
    public synchronized int contarRutinasQueUsan(int idEjercicio) throws SQLException {
        String sql = "SELECT COUNT(*) FROM rutina_ejercicios WHERE ejercicio_id = ?";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idEjercicio);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** HU-12. Elimina un ejercicio. Devuelve false si no existía. */
    public synchronized boolean eliminarEjercicio(int idEjercicio) throws SQLException {
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ejercicios WHERE id = ?")) {
            ps.setInt(1, idEjercicio);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== Rutinas =====================

    /**
     * HU-07. Guarda la rutina y sus ejercicios en UNA transacción: o se guarda
     * todo, o no se guarda nada. Devuelve false si la rutina no es válida.
     */
    public synchronized boolean guardarRutina(Rutina r) throws SQLException {
        if (r == null || !r.esValida()) {
            return false;
        }
        try (Connection c = baseDatos.abrir()) {
            c.setAutoCommit(false);
            try {
                int idRutina = insertarRutina(c, r);
                insertarDetalle(c, idRutina, r.getEjercicios());
                c.commit();
                r.setId(idRutina);
                return true;
            } catch (SQLException ex) {
                c.rollback();   // deshace la rutina si falló su detalle
                throw ex;
            }
        }
    }

    /**
     * HU-08. Devuelve solo las rutinas del usuario indicado, cada una con sus
     * ejercicios en orden: así un cliente nunca ve las rutinas de otro.
     */
    public synchronized List<Rutina> listarRutinas(int idUsuario) throws SQLException {
        String sql = "SELECT r.id AS id_rutina, r.nombre AS nombre_rutina, "
                + "u.id AS id_usuario, u.nombre_usuario, u.contrasena, u.nombre_completo, u.rol, "
                + "e.id, e.nombre, e.tipo, e.descripcion, e.pasos "
                + "FROM rutinas r "
                + "JOIN usuarios u ON u.id = r.usuario_id "
                + "JOIN rutina_ejercicios d ON d.rutina_id = r.id "
                + "JOIN ejercicios e ON e.id = d.ejercicio_id "
                + "WHERE r.usuario_id = ? "
                + "ORDER BY r.id, d.orden";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                List<Rutina> lista = new ArrayList<>();
                Rutina actual = null;
                while (rs.next()) {
                    // Cada fila es un ejercicio; una rutina ocupa varias filas seguidas
                    if (actual == null || actual.getId() != rs.getInt("id_rutina")) {
                        Usuario propietario = new Usuario(rs.getInt("id_usuario"),
                                rs.getString("nombre_usuario"), rs.getString("contrasena"),
                                rs.getString("nombre_completo"), rs.getString("rol"));
                        actual = new Rutina(rs.getInt("id_rutina"),
                                rs.getString("nombre_rutina"), propietario);
                        lista.add(actual);
                    }
                    actual.agregarEjercicio(leerEjercicio(rs));
                }
                return lista;
            }
        }
    }

    /**
     * HU-13. Elimina una rutina solo si es del usuario indicado.
     * La base borra su detalle en cascada. Devuelve false si no existe o es de otro.
     */
    public synchronized boolean eliminarRutina(int idRutina, int idUsuario) throws SQLException {
        String sql = "DELETE FROM rutinas WHERE id = ? AND usuario_id = ?";
        try (Connection c = baseDatos.abrir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idRutina);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() == 1;
        }
    }

    // ===================== Métodos privados de apoyo =====================

    private int insertarRutina(Connection c, Rutina r) throws SQLException {
        String sql = "INSERT INTO rutinas (nombre, usuario_id) VALUES (?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getNombre());
            ps.setInt(2, r.getPropietario().getId());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }
        }
    }

    private void insertarDetalle(Connection c, int idRutina, List<Ejercicio> ejercicios) throws SQLException {
        String sql = "INSERT INTO rutina_ejercicios (rutina_id, ejercicio_id, orden) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int orden = 1;
            for (Ejercicio e : ejercicios) {
                ps.setInt(1, idRutina);
                ps.setInt(2, e.getId());
                ps.setInt(3, orden++);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Pone nombre, tipo, descripción y pasos en los parámetros 1 a 4. */
    private void ponerDatos(PreparedStatement ps, Ejercicio e) throws SQLException {
        ps.setString(1, e.getNombre());
        ps.setString(2, e.getTipo().name());
        ps.setString(3, e.getDescripcion());
        ps.setString(4, e.getPasosEjecucion());
    }

    private Usuario leerUsuario(ResultSet rs) throws SQLException {
        return new Usuario(rs.getInt("id"), rs.getString("nombre_usuario"), rs.getString("contrasena"),
                rs.getString("nombre_completo"), rs.getString("rol"));
    }

    private Ejercicio leerEjercicio(ResultSet rs) throws SQLException {
        return new Ejercicio(rs.getInt("id"), rs.getString("nombre"),
                TipoEjercicio.valueOf(rs.getString("tipo")),
                rs.getString("descripcion"), rs.getString("pasos"));
    }
}
