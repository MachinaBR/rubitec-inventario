# Verificación del acceso local

Fecha: 29 de noviembre de 2026. Entorno: Windows, Java 21 y perfil local con H2.

Se sustituyeron las contraseñas predeterminadas por dos claves aleatorias distintas generadas con SecureRandom. El lanzador las guarda en backend/.env.local.properties y las muestra únicamente en la terminal local. El archivo queda excluido de Git y del contexto de construcción Docker. Producción conserva sus variables obligatorias y no importa ese archivo.

Comprobaciones realizadas:

| Comprobación | Resultado observado |
| --- | --- |
| Ejecutar el preparador con Java 21 | Creó el archivo privado sin modificar la base de datos |
| Ejecutarlo por segunda vez | Conservó el mismo archivo; su SHA-256 no cambió |
| Cargar la configuración de Spring con el perfil local | Importó correctamente las claves de ambos perfiles |
| Consultar git check-ignore | Confirmó la exclusión del archivo privado |
| Repetir mvn test con credenciales temporales generadas por JUnit | 10 pruebas aprobadas; 0 fallos, 0 errores, 0 omitidas |

La sesión local que ya estaba abierta conserva su configuración en memoria hasta reiniciar el backend. Tras el reinicio se usan las claves que muestra el lanzador. Este registro no contiene contraseñas.
