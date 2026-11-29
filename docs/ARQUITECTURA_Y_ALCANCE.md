# Arquitectura y alcance del MVP

## Continuidad del momento 2

Se mantienen React, Java con Spring Boot, PostgreSQL y el caso de uso del portátil RBT-00005 devuelto por MAB con una falla de batería. Se conserva la separación entre ubicación física y estado técnico.

El MVP reduce algunas entidades del diseño para concentrarse en el flujo funcional exigido por la actividad. Estas simplificaciones deben explicarse en el informe, sin afirmar que ya se implementó todo el modelo conceptual.

| Elemento del diseño | Implementación de esta versión |
| --- | --- |
| Equipo / ficha técnica | Tabla `equipos`; especificaciones básicas en la misma entidad |
| Evento / movimiento / revisión | Tabla `eventos`, discriminada por tipo; fecha, usuario y datos del movimiento |
| Pendiente | Tabla `pendientes`, asociada al equipo; cierre con acción y fecha |
| Usuario y perfiles | Dos cuentas configuradas por entorno; autorización en Spring Security |
| Empresa | Nombre almacenado en el alquiler y evento; catálogo independiente futuro |
| Documento / EventoDocumento | Referencia de consecutivo en el movimiento; adjuntos y relación múltiple futuros |
| RanuraRAM | No implementada; se conserva RAM instalada y se prevé la ampliación del modelo |

## Flujo y persistencia

React llama a la API con `fetch` y un encabezado de autorización explícito. Spring valida JSON, perfil y reglas de negocio. El servicio toma un bloqueo de escritura del equipo, actualiza su estado e inserta el evento en una transacción. PostgreSQL conserva los registros. Si falla una escritura, la transacción se revierte.

La autenticación HTTP Basic se utiliza únicamente sobre HTTPS al publicar. El frontend conserva las credenciales en memoria y no utiliza cookies de sesión. No se trata todavía de un sistema completo de gestión de identidades: no hay registro de usuarios, recuperación de contraseña ni permisos configurables desde la interfaz.

## Recursos REST

`/api/productos` es un alias de `/api/equipos`, con las mismas operaciones y permisos.

| Método | Ruta | Perfil | Resultado principal |
| --- | --- | --- | --- |
| GET | `/api/health` | Público | Estado de API y conexión a base de datos |
| GET | `/api/sesion` | Ambos | Usuario y perfiles autenticados |
| GET | `/api/resumen` | Ambos | Totales de inventario y disponibilidad |
| GET | `/api/equipos?q=...` | Ambos | Búsqueda por ID, serial, marca o modelo |
| GET | `/api/equipos?serial=...` | Ambos | Coincidencia de serial |
| GET | `/api/equipos/{id}` | Ambos | Ficha, stock y pendientes |
| POST | `/api/equipos` | Técnico | Alta, 201; queda pendiente de revisión |
| PUT | `/api/equipos/{id}` | Técnico | Actualiza ficha y conserva antes/después |
| DELETE | `/api/equipos/{id}` | Técnico | Baja lógica, 204 |
| GET | `/api/equipos/{id}/historial` | Ambos | Eventos del equipo, del más reciente al más antiguo |
| GET | `/api/movimientos` | Ambos | Últimos 200 movimientos |
| POST | `/api/movimientos` | Administración | Salida o devolución, 201 |
| POST | `/api/equipos/{id}/revisiones` | Técnico | Pruebas, hallazgos y resultado, 201 |
| POST | `/api/equipos/{id}/pendientes` | Técnico | Abre pendiente y bloquea disponibilidad, 201 |
| PATCH | `/api/pendientes/{id}` | Técnico | Cierra con acción realizada |

La API devuelve 400 por un cuerpo no válido, 401 sin autenticación, 403 sin permiso, 404 por recurso inexistente y 409 por una operación que contradice el estado actual del equipo.

Ejemplo de devolución:

```json
{
  "idRubitec": "RBT-00005",
  "tipo": "DEVOLUCION",
  "cantidad": 1,
  "empresa": "MAB",
  "entrega": "Responsable de MAB",
  "recibe": "Responsable de Rubitec",
  "documento": "MEM-DEMO-001",
  "observaciones": "El cliente reporta una falla de batería."
}
```

## Cobertura de requisitos del diseño

| Requisito | Cobertura del código | Verificación pendiente |
| --- | --- | --- |
| RF-01 Ficha | Datos básicos, CPU, GPU, RAM, almacenamiento y SO; sin ranuras | API y formulario |
| RF-02 Consulta | ID, serial, ubicación, estado, pendientes e historial | Navegación y búsquedas reales |
| RF-03 Salida | Cliente, responsables, fecha del servidor y referencia documental | API y stock en PostgreSQL |
| RF-04 Devolución | Retorno a bodega y pendiente de revisión | Flujo y devolución repetida |
| RF-05 Revisión | Pruebas, hallazgos, usuario y resultado | Interfaz y permisos |
| RF-06 Pendientes | Apertura y cierre; acción realizada y responsable | Flujo con varios pendientes |
| RF-07 Soportes | Parcial: solo consecutivo; no archivos ni soporte compartido | Función completa futura |
| RF-08 Historial | Eventos cronológicos y cambio de ficha con antes/después | Transacciones de integración |
| RNF-01 Usabilidad | Búsqueda y acceso directo a ficha | Comprobar con usuarios |
| RNF-02 Rendimiento | Consulta SQL y carga de pendientes por lote | Medir 20 búsquedas con 1.000 equipos |
| RNF-03 Acceso | Reglas del servidor y pruebas preparadas | Ejecutar pruebas de perfiles |
| RNF-04 Integridad | Transacciones y prueba de fallo de persistencia preparada | Ejecutar contra PostgreSQL |

## Límites conocidos

La lista de equipos y el historial no están paginados. Las fechas de eventos se asignan en el servidor; no hay carga de movimientos históricos. Los datos de demostración son ficticios. El perfil local H2 facilita practicar, pero la entrega desplegada debe verificarse con PostgreSQL. Faltan migraciones versionadas y una validación completa de la aplicación en ejecución.
