# Pruebas manuales del backend local

Fecha de la sesión: 29 de noviembre de 2026, hora de Colombia.

Jhonny ejecutó las solicitudes en Thunder Client dentro de Visual Studio Code, sobre la API local en el puerto 8080. Los resultados de esta tabla se observaron en las capturas que aportó durante la sesión. Se usaron equipos y cuentas de demostración y una base H2 en archivo.

| Caso | Solicitud | Resultado observado |
| --- | --- | --- |
| Disponibilidad del servicio | GET /api/health | 200; estado UP; servicio rubitec-api. |
| Listado autenticado | GET /api/equipos, como técnico | 200; equipos con ubicación, estado técnico, stock y disponibilidad. |
| Creación | POST /api/equipos, como técnico | 201; creó RBT-00010, serial DEMO-PRUEBA-010, RAM de 16 GB y versión 0. |
| Edición | PUT /api/equipos/RBT-00010, como técnico | Respuesta con RAM de 32 GB y versión 1. La captura de la respuesta correcta no incluye la franja del código HTTP. |
| Baja lógica | DELETE /api/equipos/RBT-00010, como técnico | 204; respuesta vacía. |
| Salida | POST /api/movimientos, como administración | 201; RBT-00001 salió de BODEGA a CLIENTE para MAB, cantidad 1. |
| Stock después de salida | GET /api/equipos/RBT-00001 | 200; ubicación CLIENTE, empresa MAB, stock 0 y disponible false. |
| Segunda salida sin stock | POST /api/movimientos sobre RBT-00001 | 409; mensaje de stock disponible insuficiente. |
| Devolución | POST /api/movimientos, como administración | 201; RBT-00001 pasó de CLIENTE a BODEGA. |
| Stock después de devolución | GET /api/equipos/RBT-00001 | 200; stock 1, ubicación BODEGA, PENDIENTE_REVISION y disponible false. |
| Revisión técnica | POST /api/equipos/RBT-00001/revisiones, como técnico | 201; evento REVISION con resultado LISTO. Las pruebas y los hallazgos se identificaron como simulación académica. |
| Disponibilidad después de revisión | GET /api/equipos/RBT-00001 | 200; stock 1, estado LISTO, disponible true y versión 4. |
| Cantidad negativa | POST /api/movimientos con cantidad -1 | 400; error en cantidad: debe ser mayor que o igual a 1. |
| Equipo inexistente | POST /api/movimientos con RBT-99999 y cantidad 1 | 404; mensaje: El equipo no existe. |

## Incidencia corregida durante la prueba de edición

La primera solicitud PUT contenía idRubitec en el JSON, además de incluirlo en la URL. Ese campo no forma parte de EditarEquipo y la API rechaza los campos desconocidos: devolvió 400. Se corrigió la solicitud eliminando idRubitec del cuerpo y manteniendo version 0; la nueva respuesta mostró la RAM de 32 GB y version 1. El problema estaba en el ejemplo de solicitud facilitado durante la guía.

## Alcance de esta evidencia

Se verificó manualmente el flujo local de las operaciones indicadas, incluido el ciclo de salida, devolución y revisión. La base utilizada fue H2, no PostgreSQL. Estas observaciones no acreditan aún la interfaz React, los despliegues públicos ni los endpoints no incluidos en la tabla. Las capturas originales se incorporarán al informe final.

El resumen de las nueve pruebas automatizadas del backend se conserva por separado en [pruebas_backend.json](pruebas_backend.json).
