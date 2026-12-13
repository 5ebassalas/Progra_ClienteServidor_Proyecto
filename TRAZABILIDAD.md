# Trazabilidad de las historias de usuario

| Historia | Clases y métodos principales | Pantalla | Pruebas |
|---|---|---|---|
| HU-01 Iniciar sesión | `Usuario.coincideCredenciales`, `HashContrasena`, `GestorDatos.validarLogin`, `VentanaLogin` | 1 y 2 | P04-P08, G01 |
| HU-02 Registrar ejercicio | `GestorDatos.registrarEjercicio`, `ManejadorCliente`, `VentanaRegistrarEjercicio` | 4 | P09, P11, P13, P21-P23, G03 |
| HU-03 Ver ejercicios | `GestorDatos.listarEjercicios`, `VentanaEjercicios` | 3 | P12, G03 |
| HU-04 Filtrar por tipo | `GestorDatos.listarPorTipo`, `TipoEjercicio` | 3 | P12, G03 |
| HU-05 Ver ejecución | `GestorDatos.buscarEjercicio`, `VentanaEjercicios` | 3 | P15, P28, G03 |
| HU-06 Armar rutina | `Rutina.agregarEjercicio`, `Rutina.quitarEjercicio`, `VentanaCrearRutina` | 5 | P24, P25, P30, G04 |
| HU-07 Guardar rutina | `GestorDatos.guardarRutina` (transacción) | 5 | P16, P33 |
| HU-08 Ver mis rutinas | `GestorDatos.listarRutinas`, `VentanaMisRutinas` | 6 | P17, P18, G04 |
| HU-09 Exportar | `Rutina.generarTexto`, `VentanaMisRutinas` | 6 | G04 |
| HU-10 Varios clientes | `Servidor`, `ManejadorCliente`, `GestorDatos` (synchronized) | Todas | P32, C01-C03 |
| HU-11 Editar ejercicio | `GestorDatos.actualizarEjercicio` | 3 y 4 | P14, P15, P29, G03 |
| HU-12 Eliminar ejercicio | `GestorDatos.contarRutinasQueUsan`, `eliminarEjercicio` | 3 | P10, P20, P35, G03 |
| HU-13 Eliminar rutina | `GestorDatos.eliminarRutina` | 6 | P19, P31, P34, G04 |

Los códigos de las pruebas se explican en el plan de pruebas.
