package cliente;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import modelo.Ejercicio;
import modelo.TipoEjercicio;

/**
 * [AGREGADO] Clase base de las 6 ventanas Swing. Hereda de JFrame y las
 * ventanas heredan de ella, así que todas siguen siendo JFrame.
 * Reúne lo que el prototipo repite en todas las pantallas: tamaño 800 x 520,
 * fondo gris claro, títulos en azul, botones grises y la barra de estado
 * "Conectado al servidor". Así ese código no se copia seis veces.
 *
 * Es abstract porque no se muestra sola: solo sirve de base para las demás.
 */
public abstract class VentanaBase extends JFrame {

    // Colores y letra del prototipo (protected: los usan las clases hijas)
    protected static final Color AZUL = new Color(44, 82, 140);
    protected static final Color ROJO = new Color(200, 30, 45);
    protected static final Color VERDE = new Color(30, 120, 50);
    protected static final Color GRIS_TEXTO = new Color(110, 110, 110);
    protected static final Color FONDO = new Color(242, 242, 242);
    protected static final String LETRA = "SansSerif";

    // Conexión compartida: la misma para todas las ventanas de este cliente
    protected ClienteSocket cliente;

    private JLabel lblEstado;   // barra de estado de abajo

    // [ENTREGA FINAL] Un solo hilo que habla con el servidor, aparte del hilo de Swing.
    // Así la ventana no se congela mientras llega la respuesta, y las solicitudes
    // salen en el mismo orden en que se pidieron. Es "daemon": no impide cerrar la app.
    private static final ExecutorService HILO_RED = Executors.newSingleThreadExecutor(tarea -> {
        Thread hilo = new Thread(tarea, "Red-cliente");
        hilo.setDaemon(true);
        return hilo;
    });

    public VentanaBase(String titulo, ClienteSocket cliente) {
        super(titulo);                     // llama al constructor de JFrame
        this.cliente = cliente;
        setSize(800, 520);                 // mismo tamaño que los frames del prototipo
        setMinimumSize(new Dimension(700, 460));
        setLocationRelativeTo(null);       // centrada en la pantalla
        getContentPane().setBackground(FONDO);
        setLayout(new BorderLayout());

        // Barra de estado (abajo, en todas las pantallas)
        lblEstado = new JLabel();
        lblEstado.setFont(new Font(LETRA, Font.PLAIN, 11));
        lblEstado.setOpaque(true);
        lblEstado.setBackground(new Color(228, 228, 228));
        lblEstado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(190, 190, 190)),   // línea arriba
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));                           // margen
        add(lblEstado, BorderLayout.SOUTH);
        actualizarEstado();
    }

    /** [ENTREGA FINAL] Muestra en la barra de estado si hay conexión y con quién. */
    protected void actualizarEstado() {
        if (cliente.estaConectado()) {
            lblEstado.setText("Conectado al servidor (" + cliente.getDireccion() + ")");
            lblEstado.setForeground(Color.BLACK);
        } else {
            lblEstado.setText("Sin conexión con el servidor");
            lblEstado.setForeground(ROJO);
        }
    }

    /**
     * Envía una solicitud y devuelve los datos que vienen después de "OK|".
     * Si el servidor responde "ERROR|mensaje", lanza IOException con ese mensaje.
     * Se llama SOLO desde el hilo de red (dentro de enSegundoPlano).
     */
    protected String enviar(String solicitud) throws IOException {
        String respuesta = cliente.enviarSolicitud(solicitud);
        if (respuesta.startsWith("OK|")) {
            return respuesta.substring(3);
        }
        throw new IOException(mensajeDe(respuesta));
    }

    /**
     * [ENTREGA FINAL] Ejecuta una tarea de red en el hilo "Red-cliente" y, cuando
     * termina, entrega el resultado en el hilo de Swing (el único que puede tocar
     * las ventanas). Mientras tanto deshabilita el botón para evitar doble clic.
     *
     * @param boton      botón que inició la acción, o null
     * @param tarea      lo que se hace en segundo plano
     * @param alTerminar qué hacer con el resultado
     * @param alFallar   qué hacer con el mensaje de error
     */
    protected <T> void enSegundoPlano(JButton boton, Callable<T> tarea,
                                      Consumer<T> alTerminar, Consumer<String> alFallar) {
        if (boton != null) {
            boton.setEnabled(false);
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        HILO_RED.execute(() -> {
            T resultado = null;
            String error = null;
            try {
                resultado = tarea.call();
            } catch (IOException ex) {
                error = ex.getMessage();
            } catch (Exception ex) {
                ex.printStackTrace();
                error = "Ocurrió un error inesperado";
            }
            T valor = resultado;
            String mensaje = error;
            SwingUtilities.invokeLater(() -> {
                setCursor(Cursor.getDefaultCursor());
                if (boton != null) {
                    boton.setEnabled(true);
                }
                if (!isDisplayable()) {
                    return;   // la ventana ya se cerró: no hay nada que actualizar
                }
                actualizarEstado();
                if (mensaje == null) {
                    alTerminar.accept(valor);
                } else if (!cliente.estaConectado()) {
                    conexionPerdida();
                } else {
                    alFallar.accept(mensaje);
                }
            });
        });
    }

    /** Igual que el anterior, mostrando los errores en un cuadro de diálogo. */
    protected <T> void enSegundoPlano(JButton boton, Callable<T> tarea, Consumer<T> alTerminar) {
        enSegundoPlano(boton, tarea, alTerminar, this::mostrarError);
    }

    /**
     * [ENTREGA FINAL] Si el servidor deja de responder, la sesión ya no existe:
     * se cierran las pantallas y se vuelve al inicio de sesión.
     * VentanaLogin sobrescribe este método (polimorfismo).
     */
    protected void conexionPerdida() {
        VentanaLogin login = new VentanaLogin(cliente);
        login.mostrarAviso("Se perdió la conexión con el servidor. Inicie sesión de nuevo.");
        login.setVisible(true);
        for (Window ventana : Window.getWindows()) {
            if (ventana != login && ventana.isDisplayable()) {
                for (WindowListener oyente : ventana.getWindowListeners()) {
                    ventana.removeWindowListener(oyente);   // para que no se reabra el menú
                }
                ventana.dispose();
            }
        }
    }

    /**
     * Devuelve el texto de una respuesta sin "OK|" ni "ERROR|".
     * Ejemplo: "ERROR|Usuario o contraseña incorrectos" -> "Usuario o contraseña incorrectos".
     */
    protected String mensajeDe(String respuesta) {
        int posicion = respuesta.indexOf('|');
        return (posicion >= 0) ? respuesta.substring(posicion + 1) : respuesta;
    }

    /**
     * Crea un botón gris con borde, como los del prototipo.
     */
    protected JButton crearBoton(String texto) {
        JButton boton = new JButton(texto);
        boton.setFont(new Font(LETRA, Font.PLAIN, 12));
        boton.setBackground(new Color(224, 224, 224));
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 150)),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));
        return boton;
    }

    /**
     * Crea el título azul que llevan las pantallas arriba a la izquierda
     * ("Ejercicios", "Crear rutina", ...).
     */
    protected JLabel crearTitulo(String texto) {
        JLabel titulo = new JLabel(texto);
        titulo.setFont(new Font(LETRA, Font.BOLD, 18));
        titulo.setForeground(AZUL);
        return titulo;
    }

    /**
     * Crea una etiqueta en negrita para los campos ("Usuario", "Nombre", ...).
     */
    protected JLabel crearEtiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(new Font(LETRA, Font.BOLD, 12));
        return etiqueta;
    }

    // ===================== Tablas =====================

    /**
     * Crea el modelo de una tabla con las columnas indicadas.
     * Es una clase anónima que sobrescribe isCellEditable (polimorfismo)
     * para que el usuario no pueda escribir dentro de las celdas.
     */
    protected DefaultTableModel crearModeloTabla(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    /**
     * Crea una tabla con el estilo del prototipo: encabezado gris en negrita,
     * fila seleccionada en celeste y una sola fila seleccionable a la vez.
     */
    protected JTable crearTabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setFont(new Font(LETRA, Font.PLAIN, 12));
        tabla.setRowHeight(24);
        tabla.setGridColor(new Color(205, 205, 205));
        tabla.setSelectionBackground(new Color(184, 207, 233));
        tabla.setSelectionForeground(Color.BLACK);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);   // fondo blanco aunque haya pocas filas
        // Tamaño inicial pequeño: la tabla luego crece para llenar el espacio libre
        tabla.setPreferredScrollableViewportSize(new Dimension(280, 160));
        JTableHeader encabezado = tabla.getTableHeader();
        encabezado.setFont(new Font(LETRA, Font.BOLD, 12));
        encabezado.setBackground(new Color(214, 214, 214));
        encabezado.setReorderingAllowed(false);
        // Títulos de columna alineados a la izquierda, como en el prototipo
        ((DefaultTableCellRenderer) encabezado.getDefaultRenderer())
                .setHorizontalAlignment(SwingConstants.LEFT);
        return tabla;
    }

    // ===================== Ejercicios desde el servidor =====================

    /**
     * Pide al servidor la lista de ejercicios ("TODOS" o un tipo como "PIERNA")
     * y la convierte en una List de objetos Ejercicio del modelo.
     * La lista solo trae id, nombre y tipo; la descripción y los pasos quedan vacíos.
     * Se llama desde el hilo de red.
     */
    protected List<Ejercicio> pedirEjercicios(String tipo) throws IOException {
        String datos = enviar("LISTAR_EJERCICIOS|" + tipo);
        List<Ejercicio> lista = new ArrayList<>();
        if (datos.isEmpty()) {
            return lista;                               // no hay ejercicios: lista vacía
        }
        for (String item : datos.split("#")) {          // "1;Sentadilla;PIERNA"
            String[] campos = item.split(";");
            lista.add(new Ejercicio(Integer.parseInt(campos[0]), campos[1],
                    TipoEjercicio.valueOf(campos[2]), "", ""));
        }
        return lista;
    }

    /**
     * Pide al servidor el detalle completo de un ejercicio (con descripción y pasos).
     * Se llama desde el hilo de red.
     */
    protected Ejercicio pedirDetalle(int idEjercicio) throws IOException {
        // id|nombre|TIPO|descripcion|pasos   ("\n" -> salto de línea)
        String[] p = enviar("DETALLE_EJERCICIO|" + idEjercicio).split("\\|", -1);
        return new Ejercicio(Integer.parseInt(p[0]), p[1], TipoEjercicio.valueOf(p[2]),
                p[3].replace("\\n", "\n"), p[4].replace("\\n", "\n"));
    }

    // ===================== Navegación y mensajes =====================

    /**
     * Para las pantallas 3 a 6: al cerrarlas (con Volver, Cancelar o la X)
     * no termina la aplicación, solo se vuelve a mostrar la pantalla anterior.
     */
    protected void configurarRegreso(JFrame anterior, Runnable alVolver) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {   // se llama después de dispose()
                anterior.setVisible(true);
                alVolver.run();
            }
        });
    }

    protected void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Fidness", JOptionPane.ERROR_MESSAGE);
    }

    /** [ENTREGA FINAL] Pregunta antes de eliminar. true si el usuario dice que sí. */
    protected boolean confirmar(String pregunta) {
        return JOptionPane.showConfirmDialog(this, pregunta, "Fidness",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    protected void mostrarInformacion(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Fidness", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Revisa que un nombre no tenga los caracteres que usa el protocolo (| ; #).
     */
    protected boolean nombrePermitido(String nombre) {
        return !nombre.contains("|") && !nombre.contains(";") && !nombre.contains("#");
    }
}
