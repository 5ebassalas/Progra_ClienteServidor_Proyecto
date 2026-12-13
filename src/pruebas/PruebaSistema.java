package pruebas;

import cliente.ClienteSocket;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import modelo.Configuracion;
import servidor.ConexionBD;
import servidor.GestorDatos;
import servidor.Servidor;

/**
 * [ENTREGA FINAL] Plan de pruebas automático. No es parte del diagrama.
 *
 * Solo necesita que MariaDB/MySQL esté encendido y el script SQL ejecutado:
 * la prueba levanta su propio servidor en un puerto libre. Los datos que crea
 * empiezan con "PRUEBA" y se borran al final.
 */
public class PruebaSistema {

    private static final PrintStream CONSOLA = System.out;
    private static final PrintStream ERRORES = System.err;
    private static int correctas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) throws Exception {
        Configuracion config = new Configuracion("config/servidor.properties");
        ConexionBD baseDatos = ConexionBD.desde(config);
        GestorDatos gestor = new GestorDatos(baseDatos);

        if (!gestor.verificarConexion()) {
            CONSOLA.println("No hay base de datos: encienda MariaDB/MySQL y ejecute el script SQL.");
            System.exit(2);
        }
        silenciar();   // los mensajes del servidor no se mezclan con los resultados

        int puerto = puertoLibre();
        Servidor servidor = arrancar(puerto, gestor);

        ClienteSocket admin = conectar(puerto);
        ClienteSocket cliente = conectar(puerto);
        String marca = "PRUEBA " + (System.currentTimeMillis() % 1000000);
        int idEjercicio = 0;
        int idRutina = 0;

        try {
            // ---------- Conexión y sesión ----------
            revisar("P01", "Conexión cliente-servidor", admin.estaConectado() && cliente.estaConectado(), "");
            revisar("P02", "Conexión con la base de datos", gestor.verificarConexion(), "");
            empieza("P03", "Solicitud sin iniciar sesión", cliente,
                    "LISTAR_EJERCICIOS|TODOS", "ERROR|Debe iniciar sesión primero");
            empieza("P04", "Contraseña incorrecta", cliente,
                    "LOGIN|cliente1|otra", "ERROR|Usuario o contraseña incorrectos");
            empieza("P05", "Intento de inyección SQL en el login", cliente,
                    "LOGIN|' OR '1'='1|x", "ERROR|Usuario o contraseña incorrectos");
            empieza("P06", "Campos de login vacíos", cliente, "LOGIN||", "ERROR|");
            empieza("P07", "Inicio de sesión del administrador", admin, "LOGIN|admin|admin123", "OK|");
            empieza("P08", "Inicio de sesión del cliente", cliente, "LOGIN|cliente1|cliente123", "OK|");

            // ---------- Permisos ----------
            empieza("P09", "Un cliente no puede registrar ejercicios", cliente,
                    "REGISTRAR_EJERCICIO|" + marca + "|PECHO|d|p", "ERROR|Solo el administrador");
            empieza("P10", "Un cliente no puede eliminar ejercicios", cliente,
                    "ELIMINAR_EJERCICIO|1", "ERROR|Solo el administrador");

            // ---------- CRUD ----------
            empieza("P11", "Crear: registrar un ejercicio", admin,
                    "REGISTRAR_EJERCICIO|" + marca + "|PECHO|Descripción de prueba|1. Uno\\n2. Dos", "OK|");
            idEjercicio = idPorNombre(admin.enviarSolicitud("LISTAR_EJERCICIOS|TODOS"), marca);
            revisar("P12", "Leer: el otro cliente ve el ejercicio nuevo",
                    idPorNombre(cliente.enviarSolicitud("LISTAR_EJERCICIOS|PECHO"), marca) == idEjercicio
                            && idEjercicio > 0, "id=" + idEjercicio);
            empieza("P13", "Nombre de ejercicio repetido", admin,
                    "REGISTRAR_EJERCICIO|" + marca + "|PECHO|d|p", "ERROR|Ya existe un ejercicio");
            empieza("P14", "Actualizar el ejercicio", admin,
                    "ACTUALIZAR_EJERCICIO|" + idEjercicio + "|" + marca + " editado|BRAZO|Cambiada|1. Nuevo",
                    "OK|");
            String detalle = cliente.enviarSolicitud("DETALLE_EJERCICIO|" + idEjercicio);
            revisar("P15", "Leer: el detalle muestra los datos nuevos",
                    detalle.equals("OK|" + idEjercicio + "|" + marca + " editado|BRAZO|Cambiada|1. Nuevo"), detalle);

            empieza("P16", "Crear: guardar una rutina", cliente,
                    "GUARDAR_RUTINA|" + marca + "|" + idEjercicio + ",1", "OK|");
            idRutina = idPorNombre(cliente.enviarSolicitud("LISTAR_RUTINAS"), marca);
            revisar("P17", "Leer: la rutina conserva el orden de sus ejercicios",
                    cliente.enviarSolicitud("LISTAR_RUTINAS")
                            .contains(idRutina + ";" + marca + ";" + idEjercicio + ",1"), "id=" + idRutina);
            revisar("P18", "Un usuario no ve las rutinas de otro",
                    idPorNombre(admin.enviarSolicitud("LISTAR_RUTINAS"), marca) == 0, "");
            empieza("P19", "Un usuario no puede borrar la rutina de otro", admin,
                    "ELIMINAR_RUTINA|" + idRutina, "ERROR|No existe esa rutina");
            empieza("P20", "No se elimina un ejercicio usado en una rutina", admin,
                    "ELIMINAR_EJERCICIO|" + idEjercicio, "ERROR|No se puede eliminar");

            // ---------- Entradas incorrectas ----------
            empieza("P21", "Ejercicio con campos vacíos", admin,
                    "REGISTRAR_EJERCICIO||PECHO|d|p", "ERROR|Todos los campos");
            empieza("P22", "Tipo de ejercicio inválido", admin,
                    "REGISTRAR_EJERCICIO|x|CUELLO|d|p", "ERROR|La solicitud tiene datos inválidos");
            empieza("P23", "Nombre de ejercicio de más de 80 caracteres", admin,
                    "REGISTRAR_EJERCICIO|" + "x".repeat(81) + "|PECHO|d|p", "ERROR|Todos los campos");
            empieza("P24", "Rutina sin ejercicios", cliente, "GUARDAR_RUTINA|" + marca + "|", "ERROR|");
            empieza("P25", "Rutina con un ejercicio repetido", cliente,
                    "GUARDAR_RUTINA|" + marca + "|1,1", "ERROR|La rutina necesita");
            empieza("P26", "Id que no es un número", cliente,
                    "DETALLE_EJERCICIO|abc", "ERROR|La solicitud tiene datos inválidos");
            empieza("P27", "Comando desconocido", cliente, "BORRAR_TODO", "ERROR|Solicitud no reconocida");

            // ---------- Datos inexistentes ----------
            empieza("P28", "Detalle de un ejercicio que no existe", cliente,
                    "DETALLE_EJERCICIO|999999", "ERROR|No existe el ejercicio");
            empieza("P29", "Editar un ejercicio que no existe", admin,
                    "ACTUALIZAR_EJERCICIO|999999|x|PECHO|d|p", "ERROR|No existe el ejercicio");
            empieza("P30", "Rutina con un ejercicio que no existe", cliente,
                    "GUARDAR_RUTINA|" + marca + "|999999", "ERROR|Uno de los ejercicios ya no existe");
            empieza("P31", "Eliminar una rutina que no existe", cliente,
                    "ELIMINAR_RUTINA|999999", "ERROR|No existe esa rutina");

            // ---------- Desconexiones ----------
            Socket caido = new Socket("localhost", puerto);
            caido.setSoLinger(true, 0);
            caido.close();   // se corta de golpe, sin enviar SALIR
            Thread.sleep(100);
            empieza("P32", "Un cliente cae de golpe y los demás siguen", cliente,
                    "LISTAR_EJERCICIOS|TODOS", "OK|");

            // ---------- Persistencia ----------
            admin.desconectar();
            cliente.desconectar();
            servidor.detener();
            puerto = puertoLibre();
            servidor = arrancar(puerto, new GestorDatos(baseDatos));
            admin = conectar(puerto);
            cliente = conectar(puerto);
            admin.enviarSolicitud("LOGIN|admin|admin123");
            cliente.enviarSolicitud("LOGIN|cliente1|cliente123");
            revisar("P33", "Persistencia: la información sigue tras reiniciar el servidor",
                    idPorNombre(cliente.enviarSolicitud("LISTAR_RUTINAS"), marca) == idRutina
                            && idPorNombre(cliente.enviarSolicitud("LISTAR_EJERCICIOS|BRAZO"),
                                    marca + " editado") == idEjercicio, "");

            // ---------- Eliminar ----------
            empieza("P34", "Eliminar: la rutina propia", cliente, "ELIMINAR_RUTINA|" + idRutina, "OK|");
            empieza("P35", "Eliminar: el ejercicio ya sin uso", admin,
                    "ELIMINAR_EJERCICIO|" + idEjercicio, "OK|");
            revisar("P36", "Lo eliminado ya no aparece",
                    idPorNombre(cliente.enviarSolicitud("LISTAR_RUTINAS"), marca) == 0
                            && cliente.enviarSolicitud("DETALLE_EJERCICIO|" + idEjercicio).startsWith("ERROR|"), "");

            // ---------- Errores de conexión ----------
            ClienteSocket sinServidor = new ClienteSocket("localhost", puertoLibre());
            revisar("P37", "Conectar con el servidor apagado", !sinServidor.conectar(), "");
            probarServidorQueCierra();
            probarBaseCaida();
        } finally {
            limpiar(puerto, marca);
            servidor.detener();
        }

        CONSOLA.println("\nRESULTADO: " + correctas + " correctas, " + fallidas + " fallidas.");
        System.exit(fallidas == 0 ? 0 : 1);
    }

    // P38: el servidor cierra la conexión a mitad de la sesión
    private static void probarServidorQueCierra() throws Exception {
        try (ServerSocket falso = new ServerSocket(0)) {
            Thread cierra = new Thread(() -> {
                try {
                    falso.accept().close();
                } catch (IOException ex) {
                    ERRORES.println("Servidor de prueba: " + ex.getMessage());
                }
            });
            cierra.start();
            ClienteSocket c = conectar(falso.getLocalPort());
            cierra.join();
            String r = c.enviarSolicitud("LOGIN|admin|admin123");
            revisar("P38", "Se cae el servidor: el cliente avisa sin cerrarse",
                    r.equals("ERROR|Se perdió la conexión con el servidor") && !c.estaConectado(), r);
        }
    }

    // P39 y P40: el servidor funciona, pero la base de datos no responde
    private static void probarBaseCaida() throws Exception {
        GestorDatos roto = new GestorDatos(
                new ConexionBD("jdbc:mariadb://localhost:1/fidness?connectTimeout=2000", "x", "x"));
        int puerto = puertoLibre();
        Servidor servidor = arrancar(puerto, roto);
        ClienteSocket c = conectar(puerto);
        empieza("P39", "Base de datos caída: mensaje de error claro", c,
                "LOGIN|admin|admin123", "ERROR|No se pudo acceder a la base de datos");
        empieza("P40", "Base de datos caída: el servidor sigue respondiendo", c, "SALIR", "OK|Hasta luego");
        c.desconectar();
        servidor.detener();
    }

    // ===================== Apoyo =====================

    private static void revisar(String codigo, String nombre, boolean bien, String detalle) {
        if (bien) {
            correctas++;
            CONSOLA.println("[OK]    " + codigo + "  " + nombre);
        } else {
            fallidas++;
            CONSOLA.println("[FALLA] " + codigo + "  " + nombre + "  -> " + detalle);
        }
    }

    // Envía la solicitud y revisa que la respuesta empiece con lo esperado
    private static void empieza(String codigo, String nombre, ClienteSocket c,
                                String solicitud, String esperado) {
        String respuesta = c.enviarSolicitud(solicitud);
        revisar(codigo, nombre, respuesta.startsWith(esperado), respuesta);
    }

    // Busca "id;nombre;..." dentro de una lista del protocolo; 0 si no está
    private static int idPorNombre(String respuesta, String nombre) {
        if (!respuesta.startsWith("OK|") || respuesta.length() == 3) {
            return 0;
        }
        for (String item : respuesta.substring(3).split("#")) {
            String[] campos = item.split(";");
            if (campos[1].equals(nombre)) {
                return Integer.parseInt(campos[0]);
            }
        }
        return 0;
    }

    private static Servidor arrancar(int puerto, GestorDatos gestor) throws InterruptedException {
        Servidor servidor = new Servidor(puerto, gestor);
        Thread hilo = new Thread(servidor::iniciar, "Servidor-prueba");
        hilo.setDaemon(true);
        hilo.start();
        return servidor;
    }

    // Reintenta mientras el servidor termina de abrir el puerto
    private static ClienteSocket conectar(int puerto) throws InterruptedException {
        ClienteSocket c = new ClienteSocket("localhost", puerto);
        for (int intento = 0; intento < 50 && !c.conectar(); intento++) {
            Thread.sleep(100);
        }
        return c;
    }

    private static int puertoLibre() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }

    private static void silenciar() {
        PrintStream nada = new PrintStream(OutputStream.nullOutputStream());
        System.setOut(nada);
        System.setErr(nada);
    }

    // Borra lo que haya quedado de la prueba, incluso si algo falló a la mitad
    private static void limpiar(int puerto, String marca) throws InterruptedException {
        for (String[] usuario : new String[][]{{"cliente1", "cliente123"}, {"admin", "admin123"}}) {
            ClienteSocket c = conectar(puerto);
            c.enviarSolicitud("LOGIN|" + usuario[0] + "|" + usuario[1]);
            borrar(c, c.enviarSolicitud("LISTAR_RUTINAS"), marca, "ELIMINAR_RUTINA|");
            if (usuario[0].equals("admin")) {
                borrar(c, c.enviarSolicitud("LISTAR_EJERCICIOS|TODOS"), marca, "ELIMINAR_EJERCICIO|");
            }
            c.desconectar();
        }
    }

    private static void borrar(ClienteSocket c, String respuesta, String marca, String comando) {
        if (!respuesta.startsWith("OK|") || respuesta.length() == 3) {
            return;
        }
        List<String> ids = new ArrayList<>();
        for (String item : respuesta.substring(3).split("#")) {
            String[] campos = item.split(";");
            if (campos[1].startsWith(marca)) {
                ids.add(campos[0]);
            }
        }
        for (String id : ids) {
            c.enviarSolicitud(comando + id);
        }
    }
}
