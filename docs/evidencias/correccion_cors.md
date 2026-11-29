# Corrección de la conexión del navegador

Fecha: 29 de noviembre de 2026, hora de Colombia.

## Problema observado

Vite inició en http://localhost:5173 y la pantalla de acceso de RUBITEC cargó en el navegador. Al ingresar con la cuenta de administración de demostración, la interfaz mostró un error de conexión. En paralelo, GET http://127.0.0.1:8080/api/health respondió con estado UP. La API estaba disponible, pero el ingreso desde el navegador no se completó.

## Reproducción y corrección

Se añadió una prueba de integración para la solicitud previa del navegador (OPTIONS) al recurso de sesión desde http://localhost:5173. Antes de cambiar la configuración, respondió 403 con el cuerpo Invalid CORS request, cuando se esperaba 200. El registro local de esa ejecución es backend/target/cors-antes.log.

La fuente de configuración CORS se conectó explícitamente con la cadena de seguridad en SeguridadConfig. Se conservó la lista de orígenes configurados y la autenticación de la API.

La prueba también verifica la lectura de sesión autenticada, el 401 sin credenciales con cabeceras CORS legibles y el rechazo de un origen ajeno a la lista. Después de la corrección, las diez pruebas de integración pasaron: 0 fallos, 0 errores y 0 omitidas. El registro local es backend/target/cors-despues.log. El resumen persistente está en [pruebas_backend.json](pruebas_backend.json).

## Compilación de React

Se ejecutó npm run build sobre las dependencias instaladas realmente. Vite 7.3.8 transformó 29 módulos y terminó correctamente en 2,15 segundos. Se generaron index.html y los recursos CSS y JavaScript en frontend/dist. Los archivos compilados y las dependencias se excluyen del ZIP del código; package-lock.json sí se incluye.

## Verificación posterior en el navegador

El backend se reinició y el registro local confirmó su inicio el 29 de noviembre de 2026 a las 13:30:43, hora de Colombia. Después se verificaron el ingreso con administración y técnico, la lectura del inventario y el ciclo de devolución, pendiente, cierre, revisión y nueva salida desde React. Los resultados se detallan en [pruebas_interfaz_local.md](pruebas_interfaz_local.md). La corrección de CORS quedó confirmada en la ejecución local; PostgreSQL y los despliegues siguen pendientes.

Referencia técnica: Spring. (s. f.). CORS. Spring Security. https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html
