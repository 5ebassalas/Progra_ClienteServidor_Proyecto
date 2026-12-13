package servidor;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import modelo.Configuracion;

/**
 * [ENTREGA FINAL] Sabe cómo conectarse a la base de datos con JDBC.
 * GestorDatos le pide una conexión nueva en cada operación y la cierra al terminar
 * (try-with-resources). Si la base de datos se apaga y se vuelve a encender,
 * la siguiente operación funciona sin reiniciar el servidor.
 */
public class ConexionBD {

    private final String url;
    private final String usuario;
    private final String clave;

    public ConexionBD(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    /** Toma los datos de config/servidor.properties. */
    public static ConexionBD desde(Configuracion config) {
        return new ConexionBD(
                config.texto("db.url", "jdbc:mariadb://localhost:3306/fidness?allowPublicKeyRetrieval=true"),
                config.texto("db.usuario", "fidness_app"),
                config.texto("db.clave", "fidness123"));
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public String getUrl() {
        return url;
    }
}
