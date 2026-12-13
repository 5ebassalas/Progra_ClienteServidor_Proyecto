package servidor;

import modelo.Configuracion;

public class ServidorMain {

    public static void main(String[] args) {
        // [ENTREGA FINAL] El puerto y la base de datos salen de config/servidor.properties
        Configuracion config = new Configuracion("config/servidor.properties");
        GestorDatos gestorDatos = new GestorDatos(ConexionBD.desde(config));
        Servidor servidor = new Servidor(config.puerto("servidor.puerto", 5000), gestorDatos);
        servidor.iniciar();
    }
}
