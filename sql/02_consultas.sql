-- ============================================================
--  Fidness - Consultas que usa el sistema (clase GestorDatos)
--  Sirven para revisar en MySQL Workbench lo que hace la aplicación.
--  Los valores de ejemplo están donde el programa usa "?".
-- ============================================================
USE fidness;

-- HU-01  Iniciar sesión (la contraseña se comprueba en Java contra el hash)
SELECT id, nombre_usuario, contrasena, nombre_completo, rol
  FROM usuarios WHERE nombre_usuario = 'cliente1';

-- HU-02  Registrar un ejercicio
-- INSERT INTO ejercicios (nombre, tipo, descripcion, pasos) VALUES (?, ?, ?, ?);

-- HU-03  Ver la lista de ejercicios
SELECT id, nombre, tipo, descripcion, pasos FROM ejercicios ORDER BY id;

-- HU-04  Filtrar por tipo
SELECT id, nombre, tipo FROM ejercicios WHERE tipo = 'PIERNA' ORDER BY id;

-- HU-05  Detalle de un ejercicio
SELECT * FROM ejercicios WHERE id = 1;

-- HU-07  Guardar una rutina (las dos inserciones van en UNA transacción)
-- INSERT INTO rutinas (nombre, usuario_id) VALUES (?, ?);
-- INSERT INTO rutina_ejercicios (rutina_id, ejercicio_id, orden) VALUES (?, ?, ?);

-- HU-08  Ver mis rutinas con sus ejercicios, en orden
SELECT r.id, r.nombre AS rutina, d.orden, e.nombre AS ejercicio, e.tipo
  FROM rutinas r
  JOIN rutina_ejercicios d ON d.rutina_id = r.id
  JOIN ejercicios e        ON e.id = d.ejercicio_id
 WHERE r.usuario_id = 2
 ORDER BY r.id, d.orden;

-- HU-11  Editar un ejercicio
-- UPDATE ejercicios SET nombre = ?, tipo = ?, descripcion = ?, pasos = ? WHERE id = ?;

-- HU-12  Eliminar un ejercicio (primero se revisa que ninguna rutina lo use)
-- SELECT COUNT(*) FROM rutina_ejercicios WHERE ejercicio_id = ?;
-- DELETE FROM ejercicios WHERE id = ?;

-- HU-13  Eliminar una rutina propia (su detalle se borra en cascada)
-- DELETE FROM rutinas WHERE id = ? AND usuario_id = ?;
