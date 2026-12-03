# Pruebas y evidencias

Fecha de preparación: 29 de noviembre de 2026.

## Qué se comprobó

Se compilaron con `javac --release 21` las reglas de inventario y su verificador aislado. Se ejecutaron 155 comprobaciones que cubren combinaciones de activo/inactivo, ubicación, condición técnica, pendientes, stock, salidas, devoluciones, cantidades inválidas y revisiones.

Resultado observado: `155 comprobaciones de reglas completadas correctamente.`

Después se compiló el backend completo y se ejecutaron sus diez pruebas de integración con MockMvc y H2: **10 pruebas, 0 fallos, 0 errores, 0 omitidas**. Se verificaron los perfiles, las credenciales incorrectas, los movimientos, el stock, los pendientes, la baja lógica, el historial, la concurrencia, el rollback y CORS. El resumen de cada caso y su tiempo está en `evidencias/pruebas_backend.json`.

La prueba local usa H2 y MockMvc. Además, se observaron catorce casos HTTP en Thunder Client, documentados en el [registro de API](evidencias/pruebas_manuales_backend.md), y el [flujo principal desde React](evidencias/pruebas_interfaz_local.md). Después, la [ejecución de GitHub Actions](https://github.com/MachinaBR/rubitec-inventario/actions/runs/46303878781) repitió las diez pruebas con PostgreSQL 16.16, sin fallos, errores ni casos omitidos, empaquetó el JAR y compiló React. El [resumen de CI](evidencias/github_actions.json) identifica el commit y ambos trabajos aprobados.

## Qué no se pudo comprobar todavía

El entorno de preparación no pudo resolver inicialmente el servidor de dependencias de Maven. Se prepararon Maven 3.10.2 y Microsoft OpenJDK 21.0.13.1 y se aprovecharon las dependencias descargadas al ejecutar el comprobador desde la sesión de Windows. Las diez pruebas se ejecutaron en la copia corregida y terminaron sin fallos.

El empaquetado local inicial necesitó dependencias que no estaban en la caché. Esa limitación quedó superada en GitHub Actions, donde `mvn -B verify` generó el JAR ejecutable con BUILD SUCCESS. La API local se inició con INICIAR_BACKEND.cmd desde la sesión normal de Windows y sus respuestas HTTP se verificaron.

Se prepararon Node.js 24.22.3 y npm 11.19.1 para la ejecución local de Vite 7.3.8. La compilación local y la de GitHub Actions terminaron correctamente. El fallo inicial de CORS se corrigió y, después del reinicio, el ingreso y el flujo principal desde React funcionaron. La [corrección y su prueba](evidencias/correccion_cors.md) están documentadas.

## Comprobación en producción del 1 de diciembre de 2026

Se consultaron la [web en Vercel](https://rubitec-inventario.vercel.app) y la [API en Render](https://rubitec-api.onrender.com/api/health) por HTTPS. Las solicitudes de la siguiente tabla comprueban el acceso público y la respuesta de la API sin credenciales.

| Solicitud | Resultado observado |
| --- | --- |
| `GET /` y los archivos JavaScript y CSS de la página | HTTP 200 en los tres recursos. El JavaScript publicado usa `https://rubitec-api.onrender.com/api`. |
| `GET /api/health` | HTTP 200. La API devolvió `estado: UP` y `servicio: rubitec-api`. |
| `GET /api/sesion` sin cabecera `Origin` | HTTP 401, correspondiente a una sesión sin credenciales. |
| `OPTIONS /api/sesion` con el origen de Vercel | A las 09:56 (hora de Colombia) la API respondió HTTP 200, permitió el método `GET` y las cabeceras `authorization` y `content-type`, y devolvió el origen exacto `https://rubitec-inventario.vercel.app`. |
| `GET /api/sesion` con el origen de Vercel y sin credenciales | HTTP 401 con `Access-Control-Allow-Origin: https://rubitec-inventario.vercel.app`. Así, el navegador puede entregar la respuesta de autenticación a la interfaz. |

En la primera consulta, a las 09:49, Render respondió HTTP 403 a la solicitud previa. A las 09:56, con la nueva configuración de `CORS_ORIGINS` desplegada, se obtuvieron los resultados de la tabla. El [cambio en el Blueprint](https://github.com/MachinaBR/rubitec-inventario/commit/05e26d3040aa60ed8d8be9019896a1f0a282d9c6) conserva el dominio permitido.

### Alta de un equipo desde la web publicada

El usuario `tecnico` inició sesión y registró el Lenovo ThinkPad T480 con ID `RBT-00005` y serial `PRUEBA-WEB/005`. La pantalla confirmó «Equipo registrado en bodega y pendiente de revisión». El inventario mostró una sola fila para ese ID.

| Equipos activos | En bodega | Listos para entregar | En alquiler |
| ---: | ---: | ---: | ---: |
| 1 | 1 | 0 | 0 |

El alta incorporó una unidad al stock físico. Su condición técnica inicial fue «Pendiente de revisión» y la ficha figuró como «No disponible».

Durante un intento anterior, la interfaz agotó su espera de 20 segundos. El [ajuste del cliente](https://github.com/MachinaBR/rubitec-inventario/commit/7131f2af4d254dd9f2040990002b8bd9b7e2dd82) amplió el plazo a dos minutos. En una prueba con tiempo simulado, la solicitud de inicio de sesión recibió correctamente una respuesta tras 65 segundos. Al agotar el plazo de un alta, el cliente envió una sola solicitud e indicó buscar el ID antes de volver a guardarlo.

### Demora al guardar desde la web

El 1 de diciembre, a las 20:16 de Colombia, la primera consulta a `/api/health` respondió HTTP 200 en 38,1 segundos. La consulta siguiente tardó 5,0 segundos. El endpoint ejecutó `SELECT 1` en PostgreSQL en ambas ocasiones. Render también aceptó la solicitud previa del navegador para enviar una revisión desde el dominio de Vercel con `POST`, `Authorization` y `Content-Type`.

La interfaz comprueba la conexión tras una pausa prolongada antes de enviar cambios. Al recibir la confirmación de la API, muestra el resultado y actualiza la lista de equipos en segundo plano. Los contadores usan el stock y la disponibilidad que devuelve esa lista. El historial y los movimientos se consultan al abrir sus vistas.

En una prueba local de la interfaz compilada se simularon un error de red y una respuesta HTTP 503 durante la comprobación previa. En ambos casos, el formulario conservó los campos, mostró el aviso y envió cero solicitudes de guardado. También se simuló la pérdida de la respuesta después de guardar. El historial permitió confirmar la revisión con un solo envío.

### Revisión técnica en producción

En la web publicada, el perfil `tecnico` guardó la revisión del Lenovo ThinkPad T480 `RBT-00005` con el resultado «Listo para entregar». La pantalla mostró «Revisión técnica guardada». La unidad siguió en bodega y pasó a estar disponible para alquiler.

| Estado observado | Equipos activos | En bodega | Listos para entregar | En alquiler |
| --- | ---: | ---: | ---: | ---: |
| Tras el alta | 1 | 1 | 0 | 0 |
| Tras guardar la revisión | 1 | 1 | 1 | 0 |

## Salida a alquiler en producción

El 2 de diciembre de 2026, la vista Inventario de la web publicada mostró el mensaje «Movimiento registrado. Se actualizaron las existencias». Con el perfil `admin`, el Lenovo ThinkPad T480 `RBT-00005` (serial `PRUEBA-WEB/005`) figuró en alquiler con MAB.

| Indicador | Antes de la salida | Después de la salida |
| --- | ---: | ---: |
| Equipos activos | 1 | 1 |
| En bodega | 1 | 0 |
| Listos para entregar | 1 | 0 |
| En alquiler | 0 | 1 |

La ficha conservó el resultado «Listo para entregar» de la revisión técnica. Al pasar a MAB, su disponibilidad cambió a «No disponible». El contador de listos para entregar refleja cuántos equipos pueden salir de bodega en ese momento. [Captura del inventario después de la salida](evidencias/salida-alquiler-mab.png)

## Devolución en producción

El 2 de diciembre de 2026, después de la salida de `RBT-00005` a MAB, Administración registró la entrada por devolución. La web confirmó el movimiento y el inventario pasó de cero a un equipo en bodega y de uno a cero en alquiler. El único equipo activo siguió sin estar listo para otra entrega. El selector de devolución quedó vacío al terminar el alquiler. [Captura de la confirmación y los contadores](evidencias/devolucion-mab-stock.png)

### Revisión posterior a la devolución

Después de la devolución de MAB, el perfil técnico abrió un pendiente por baja autonomía de la batería de `RBT-00005`. Al cerrarlo, dejó constancia de que el cambio de batería y la prueba sin cargador se habían simulado. El equipo permaneció en bodega durante los tres pasos.

| Acción | Pendientes abiertos | Condición técnica | Disponible para entregar |
| --- | ---: | --- | --- |
| Abrir el pendiente de batería | 1 | No listo | No |
| Cerrar el pendiente con la acción realizada | 0 | Pendiente de revisión | No |
| Guardar la nueva revisión técnica | 0 | Listo para entregar | Sí |

La web confirmó «Revisión técnica guardada». Los contadores mostraron un equipo activo, uno en bodega, uno listo para entregar y cero en alquiler.

## Cobertura de las diez pruebas de integración ejecutadas

| Caso | Resultado esperado |
| --- | --- |
| API protegida sin autenticación | 401; salud pública accesible |
| CORS desde React y desde un origen ajeno | Preflight permitido 200; sesión autenticada 200 y sin credenciales 401 legibles desde React; origen no autorizado 403 |
| Administración intenta crear equipo | 403 |
| Técnico intenta registrar movimiento | 403 |
| Alta → revisión → salida → devolución | Stock 1 → 0 → 1 y retorno pendiente de revisión |
| Segunda salida / devolución del mismo equipo | 409 y sin evento adicional |
| Cantidad -1, 0 o 2 | 400 y stock intacto |
| Equipo inexistente | 404 |
| Falla abierta y salida a alquiler | 409 |
| Cierre de pendiente sin acción | 400 |
| Cierre duplicado | 409 |
| Pendiente cerrado | Continúa sin disponibilidad hasta otra revisión |
| Serial duplicado / RAM negativa | 409 / 400 |
| Editar una versión antigua de ficha | 409 |
| Fallo de persistencia del historial | Se revierte el cambio de configuración |
| Baja de equipo | Se conserva ficha e historial |
| Dos salidas simultáneas | Solo una 201; la otra 409 |

La prueba de rollback fuerza un error real superando el tamaño de la columna `usuario` del evento. Pasó: se comprobó que la configuración anterior y el historial se conservaron. El mensaje SQL de ese caso corresponde al fallo provocado deliberadamente.

## Verificación manual de la aplicación completa

La tabla reúne los resultados de las pruebas de interfaz. Los identificadores de eventos y los soportes de los movimientos del recorrido local figuran en el [registro de la interfaz](evidencias/pruebas_interfaz_local.md).

| Prueba | Pasos | Criterio de aceptación | Resultado observado |
| --- | --- | --- | --- |
| Alta | Registrar ID y serial nuevos | Aparece en inventario, pendiente de revisión | Verificado en producción con RBT-00005 y PRUEBA-WEB/005 |
| Búsqueda | Buscar por ID y por serial | Se recupera el mismo equipo | Verificado con RBT-00005 y DEMO-LENOVO-005 |
| Devolución MAB | Devolver RBT-00005 | En bodega, stock 1, no disponible | En local, el total en bodega pasó de 3 a 4. En producción pasó de 0 a 1, con 0 listos y 0 en alquiler. |
| Pendiente | Abrir falla de batería | No listo y evento visible | La ficha de producción mostró un pendiente abierto y el equipo quedó en bodega, sin disponibilidad. |
| Reparación | Cerrar pendiente con acción | Exige nueva revisión | En producción, el cierre dejó cero pendientes y el equipo en condición «Pendiente de revisión». La acción registrada fue simulada. |
| Revisión satisfactoria | Guardar pruebas y resultado Listo | Disponible si no tiene pendientes | En local, los disponibles pasaron de 1 a 2. En producción, de 0 a 1 con RBT-00005. |
| Nueva salida | Registrar alquiler con administración | Stock físico disminuye en uno | En local, los equipos en bodega pasaron de 4 a 3. En producción, de 1 a 0 con la salida de RBT-00005 a MAB. |
| Navegación móvil | Revisar con pantalla estrecha | Formularios y ficha utilizables | El usuario confirmó desde su celular el funcionamiento de la web durante la prueba de consulta del inventario y la ficha. |
| Error de conexión | Simular una interrupción al guardar una revisión | Mensaje legible y sin falsa confirmación | Verificado en local. Ante un fallo de red previo al guardado, la interfaz mostró el aviso, conservó los campos y envió cero solicitudes de escritura. |
| Persistencia | Reiniciar backend | Se conservan los eventos | Verificado; continuaron visibles PRUEBA-SALIDA-001 y PRUEBA-DEVOLUCION-001 |
| Despliegue | Repetir flujo en URLs públicas | Mismos estados y respuestas correctas | Se verificaron el alta, la salida, la devolución y ambos movimientos en el historial. Después de cerrar el pendiente de batería y aprobar la nueva revisión, el equipo volvió a estar disponible. |

Capturar inventario antes y después, respuesta de Thunder Client o Postman, historial y enlaces reales. Las pruebas de rendimiento del momento 2 requieren una medición adicional; todavía no se evaluaron.
