# Prueba del flujo principal desde React

Fecha: 29 de noviembre de 2026. Horas de los eventos: 13:35 a 13:37, zona America/Bogota.

Entorno observado: React y Vite en http://localhost:5173, API en http://127.0.0.1:8080/api y base H2 en archivo. Se utilizaron exclusivamente equipos, cuentas y acciones de demostración. Las referencias a reparación y pruebas físicas se registraron expresamente como simulación académica.

## Resultados observados

| Comprobación | Resultado observado en las pantallas |
| --- | --- |
| Ingreso y conexión | Administración y técnico ingresaron correctamente después del reinicio del backend. |
| Inventario | Se cargaron los cuatro equipos activos con ubicación, condición técnica y disponibilidad. |
| Roles | La ficha del técnico mostró Editar ficha, Abrir pendiente y Dar de baja. Administración registró los movimientos. |
| Devolución de MAB | Se guardó la devolución de RBT-00005 con WEB-DEV-00005-001. Se mostró confirmación, el total en bodega pasó de 3 a 4 y el equipo quedó pendiente de revisión y no disponible. |
| Repetición de devolución | Después de recibir el último equipo alquilado, la lista de devoluciones quedó sin equipos elegibles y Guardar movimiento quedó deshabilitado. |
| Pendiente de batería | El técnico abrió un pendiente. La ficha mostró No listo, un pendiente abierto y el evento correspondiente en su historial. |
| Error de alistamiento | Al intentar marcar Listo con el pendiente abierto, la pantalla mostró: Cierra los pendientes abiertos antes de marcar el equipo como listo. |
| Cierre del pendiente | Se registró una acción de demostración. La ficha mostró cero pendientes abiertos y Pendiente de revisión; siguió sin disponibilidad para entregar. |
| Revisión satisfactoria | El técnico registró pruebas y hallazgos de demostración con resultado Listo. Se mostró confirmación y los disponibles para entregar pasaron de 1 a 2. |
| Nueva salida | Administración registró WEB-SAL-00005-001 hacia MAB. En bodega pasó de 4 a 3, disponibles de 2 a 1 y en alquiler de 0 a 1. |
| Historial | La ficha conservó ocho eventos: tres iniciales y cinco nuevos de devolución, apertura y cierre del pendiente, revisión y nueva salida. |
| Búsqueda | Tanto RBT-00005 como DEMO-LENOVO-005 recuperaron el equipo correspondiente. Limpiar la búsqueda restauró el listado de cuatro equipos. |
| Navegación y mensajes | Se recorrieron Inventario, Movimientos, Revisión técnica y la ficha; se observaron confirmaciones, errores e indicadores Ingresando y Guardando. |
| Persistencia después del reinicio | Los movimientos anteriores PRUEBA-SALIDA-001 y PRUEBA-DEVOLUCION-001 seguían visibles después de reiniciar el backend. |

## Eventos nuevos del caso MAB

| Evento | Identificador observado |
| --- | --- |
| Devolución | EVT-26eb3b01-4d18-4653-8a8b-b9b6db773675 |
| Pendiente abierto | EVT-472f2f8e-ee68-4bae-94bd-35df268331b1 |
| Pendiente cerrado | EVT-8aed9e65-6212-4d23-a3c0-a4167eb2dccd |
| Revisión | EVT-06beb782-833f-4b57-b2ae-42ad6a68ce02 |
| Salida | EVT-9e7619f0-b1da-4d12-92dd-3cbeb7228837 |

El pendiente de batería corresponde a PED-108c40ef-9095-4d55-910e-35372acc4b24 y quedó cerrado. El intento de alistamiento rechazado no aparece como una revisión aprobada en el historial observado.

## Estado al finalizar

- Cuatro equipos activos: tres en bodega, uno listo para entregar y uno en alquiler.
- RBT-00005 quedó nuevamente con MAB, técnicamente listo y sin pendientes abiertos, pero no disponible para otra salida por encontrarse alquilado.
- La ficha conserva la falla reportada, su cierre de demostración y todos los eventos previos.

Las pantallas fueron observadas y se tomaron capturas durante la sesión. La incorporación de los archivos de imagen al PDF final sigue pendiente. Esta evidencia corresponde al entorno local; todavía no acredita PostgreSQL, los despliegues públicos, el alta/edición/baja desde React, la pantalla estrecha ni la recuperación ante la desconexión de la API.
