# Fidness – Proyecto final

Aplicación cliente-servidor en Java para la cadena de gimnasios Fidness.
Los clientes inician sesión, consultan ejercicios por tipo, arman rutinas y las exportan a un archivo.
El administrador registra, edita y elimina ejercicios. El servidor atiende a varios clientes a la vez
(un hilo por cliente) y guarda todo en una base de datos MySQL.

**Curso:** Programación Cliente-Servidor Concurrente, Universidad Fidélitas
**Estudiante:** Sebastián Salas Chinchilla

## Requisitos

- JDK 11 o superior y Apache NetBeans (proyecto *Java with Ant*).
- MySQL Server y MySQL Workbench (probado con MySQL 8.0.46; también funciona con MariaDB).
- El controlador JDBC viene en `lib/`. No usa frameworks: Java estándar, sockets TCP, Swing y JDBC.

## Puesta en marcha

1. En MySQL Workbench abra su conexión local (root), use *File > Open SQL Script* con `sql/01_crear_base_fidness.sql` y presione el rayo (*Execute*).
2. En NetBeans: *File > Open Project* y escoja esta carpeta.
3. Servidor: abra `servidor/ServidorMain.java` y use *Run File* (Shift+F6).
4. Cliente: ejecute el proyecto con **F6**. Cada F6 abre otro cliente.

| Usuario    | Contraseña   | Nombre                     | Rol     |
|------------|--------------|----------------------------|---------|
| `admin`    | `admin123`   | Ana Rojas                  | ADMIN   |
| `cliente1` | `cliente123` | Sebastián Salas Chinchilla | CLIENTE |

## Configuración

| Archivo | Para qué |
|---|---|
| `config/servidor.properties` | Puerto del servidor y conexión a la base de datos |
| `config/cliente.properties`  | IP y puerto del servidor |

Para usar otra computadora, escriba en `servidor.host` la IP que muestra el servidor al arrancar y
permita el puerto TCP 5000 en el firewall.

## Fuera de NetBeans

Después de *Clean and Build*, desde la carpeta del proyecto (en Linux o macOS use `:` en vez de `;`):

```
java -cp "dist/Fidness.jar;lib/mariadb-java-client.jar" servidor.ServidorMain
java -jar dist/Fidness.jar
```

## Estructura

```
config/   archivos .properties
lib/      controlador JDBC (MariaDB Connector/J 2.7.6, licencia LGPL 2.1)
sql/      creación de la base y consultas
src/
  modelo/    Usuario, Ejercicio, Rutina, TipoEjercicio, Configuracion, HashContrasena
  servidor/  Servidor, ManejadorCliente, GestorDatos, ConexionBD, ServidorMain
  cliente/   ClienteSocket, ClienteMain, VentanaBase y las 6 ventanas
  pruebas/   PruebaModelo, PruebaSistema, PruebaVariosClientes
```

## Protocolo

Una línea por mensaje. La respuesta empieza con `OK|` o `ERROR|`.

```
LOGIN|usuario|contrasena
LISTAR_EJERCICIOS|TODOS (o PIERNA, ESPALDA, BRAZO, PECHO, ABDOMEN)
DETALLE_EJERCICIO|id
REGISTRAR_EJERCICIO|nombre|TIPO|descripcion|pasos          (solo ADMIN)
ACTUALIZAR_EJERCICIO|id|nombre|TIPO|descripcion|pasos      (solo ADMIN)
ELIMINAR_EJERCICIO|id                                      (solo ADMIN)
GUARDAR_RUTINA|nombre|1,5,4
LISTAR_RUTINAS
ELIMINAR_RUTINA|id
SALIR
```

## Pruebas

| Clase | Necesita | Qué prueba |
|---|---|---|
| `PruebaModelo` | nada | Clases del modelo |
| `PruebaSistema` | MySQL | 40 casos: sesión, CRUD, errores, desconexiones y persistencia |
| `PruebaVariosClientes` | el servidor encendido | 5 clientes a la vez y uno que se cae. Acepta argumentos, por ejemplo `40 50` |

La relación entre historias, clases y pantallas está en `TRAZABILIDAD.md`.
