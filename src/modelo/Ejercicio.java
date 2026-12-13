package modelo;

public class Ejercicio {

    // [ENTREGA FINAL] Largos máximos: coinciden con las columnas de la base de datos.
    public static final int MAX_NOMBRE = 80;
    public static final int MAX_DESCRIPCION = 500;
    public static final int MAX_PASOS = 5000;

    private int id;
    private String nombre;
    private TipoEjercicio tipo;
    private String descripcion;
    private String pasosEjecucion;

    public Ejercicio(int id, String nombre, TipoEjercicio tipo, String descripcion, String pasosEjecucion) {
        this.id = id;
        this.nombre = nombre;
        this.tipo = tipo;
        this.descripcion = descripcion;
        this.pasosEjecucion = pasosEjecucion;
    }

    // Texto corto con nombre y tipo, por ejemplo "Sentadilla (Pierna)".
    public String obtenerResumen() {
        return nombre + " (" + tipo + ")";   // tipo usa el toString() del enum
    }

    // true si el ejercicio es del tipo indicado. Lo usa listarPorTipo (HU-04).
    public boolean tieneTipo(TipoEjercicio tipo) {
        return this.tipo == tipo;   // los valores de un enum se comparan con ==
    }

    // [AGREGADO] Sobrescribe toString() de Object (polimorfismo).
    // Al imprimir un Ejercicio o mostrarlo en una lista, Java usa este método.
    @Override
    public String toString() {
        return obtenerResumen();
    }

    // [ENTREGA FINAL] true si tiene tipo y los tres textos están llenos, sin pasarse del largo.
    public boolean esValido() {
        return tipo != null
                && textoValido(nombre, MAX_NOMBRE)
                && textoValido(descripcion, MAX_DESCRIPCION)
                && textoValido(pasosEjecucion, MAX_PASOS);
    }

    // No puede estar vacío ni tener "|", que separa los campos de los mensajes.
    private static boolean textoValido(String texto, int maximo) {
        return texto != null && !texto.trim().isEmpty()
                && texto.length() <= maximo && !texto.contains("|");
    }

    public int getId() { return id; }
    // [AGREGADO] El servidor le asigna el id al registrar un ejercicio nuevo (HU-02).
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public TipoEjercicio getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public String getPasosEjecucion() { return pasosEjecucion; }
}
