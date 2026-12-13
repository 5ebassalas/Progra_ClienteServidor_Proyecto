package modelo;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.FileInputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * [ENTREGA FINAL] Lee un archivo .properties de la carpeta "config".
 * Así la IP, el puerto y los datos de la base de datos se cambian sin recompilar.
 * Si el archivo no existe o falta una clave, se usa el valor por defecto.
 *
 * Una propiedad de Java tiene prioridad sobre el archivo. Por ejemplo:
 *   java -Dservidor.host=192.168.1.10 -jar Fidness.jar
 */
public class Configuracion {

    private final Properties propiedades = new Properties();

    public Configuracion(String rutaArchivo) {
        File archivo = new File(rutaArchivo);
        if (!archivo.exists()) {
            System.out.println("No se encontró " + rutaArchivo + ": se usan los valores por defecto.");
            return;
        }
        try (Reader lector = new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8)) {
            propiedades.load(lector);
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("No se pudo leer " + rutaArchivo + ": " + ex.getMessage());
        }
    }

    public String texto(String clave, String porDefecto) {
        String valor = System.getProperty(clave);
        if (valor == null) {
            valor = propiedades.getProperty(clave);
        }
        return (valor == null) ? porDefecto : valor.trim();
    }

    /** Devuelve un puerto entre 1 y 65535; si el valor no sirve, usa el de por defecto. */
    public int puerto(String clave, int porDefecto) {
        String valor = texto(clave, String.valueOf(porDefecto));
        try {
            int numero = Integer.parseInt(valor);
            if (numero >= 1 && numero <= 65535) {
                return numero;
            }
        } catch (NumberFormatException ex) {
            // se avisa abajo
        }
        System.err.println("Valor inválido en " + clave + ": '" + valor + "'. Se usa " + porDefecto + ".");
        return porDefecto;
    }
}
