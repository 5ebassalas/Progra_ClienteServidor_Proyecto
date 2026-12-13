package cliente;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import modelo.Configuracion;

public class ClienteMain {

    public static void main(String[] args) {
        // [ENTREGA FINAL] La IP y el puerto salen de config/cliente.properties
        Configuracion config = new Configuracion("config/cliente.properties");
        String host = config.texto("servidor.host", "localhost");
        int puerto = config.puerto("servidor.puerto", 5000);

        SwingUtilities.invokeLater(() -> {
            textosEnEspanol();
            // Una sola conexión para toda la aplicación cliente
            ClienteSocket cliente = new ClienteSocket(host, puerto);

            // Si el servidor no está encendido, pregunta si se quiere reintentar
            while (!cliente.conectar()) {
                int opcion = JOptionPane.showConfirmDialog(null,
                        "No se pudo conectar con el servidor en " + cliente.getDireccion() + ".\n"
                        + "Verifique que el servidor esté encendido.\n\n"
                        + "¿Desea intentar de nuevo?",
                        "Fidness", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                if (opcion != JOptionPane.YES_OPTION) {
                    System.exit(0);
                }
            }

            new VentanaLogin(cliente).setVisible(true);
        });
    }

    // [ENTREGA FINAL] Botones de los cuadros de diálogo en español, sin importar el idioma del sistema
    static void textosEnEspanol() {
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
    }
}
