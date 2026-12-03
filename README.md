# RUBITEC · Inventario técnico

Aplicación académica para identificar equipos, consultar su configuración, registrar alquileres y devoluciones, documentar revisiones y conservar su historial. Da continuidad al diseño del momento 2.

**El frontend está publicado en Vercel y la API en Render.** En producción, el perfil técnico registró y revisó el Lenovo ThinkPad T480 `RBT-00005`. Administración registró su salida a MAB y su devolución. El equipo volvió a estar disponible cuando el técnico cerró el pendiente de batería y aprobó la nueva revisión. [Alta del equipo](docs/PRUEBAS.md#alta-de-un-equipo-desde-la-web-publicada) · [Salida a alquiler](docs/PRUEBAS.md#salida-a-alquiler-en-producción) · [Revisión tras la devolución](docs/PRUEBAS.md#revisión-posterior-a-la-devolución)

Las diez pruebas de integración pasaron con H2 local y con PostgreSQL 16.16 en GitHub Actions. También se completaron 155 comprobaciones de reglas, el empaquetado JAR y la compilación de React. La [ejecución de CI](https://github.com/MachinaBR/rubitec-inventario/actions/runs/46303878781) y su [resumen](docs/evidencias/github_actions.json) conservan la evidencia. El [registro de API](docs/evidencias/pruebas_manuales_backend.md) documenta catorce casos observados en Thunder Client y la [prueba de interfaz](docs/evidencias/pruebas_interfaz_local.md) registra el ciclo local del caso MAB.

## Arquitectura general

React presenta las pantallas; Spring Boot aplica permisos y reglas; PostgreSQL conserva equipos, eventos y pendientes. El navegador solicita datos JSON mediante una API REST. Los movimientos y el historial se guardan dentro de la misma transacción.

| Capa | Tecnología | Responsabilidad |
| --- | --- | --- |
| Interfaz | React 19 + Vite 7 | Inventario, movimientos, revisión, ficha e historial |
| API | Java 21 + Spring Boot 3.5 | Validación, permisos, disponibilidad y transacciones |
| Persistencia | Spring Data JPA + PostgreSQL | Datos y relaciones persistentes |
| Pruebas | JUnit, MockMvc y H2 / PostgreSQL | Flujo de API, permisos, integridad y concurrencia |
| Despliegue | Vercel y Render | Frontend en Vercel, API en Docker y PostgreSQL en Render |

Se conserva Java por continuidad con la arquitectura elegida en el momento 2. La tecnología del backend es una diferencia frente a Flask/FastAPI, mencionados en el enunciado del momento 3; no se presenta como un cumplimiento literal de esa indicación.

## Funciones implementadas en el código

- Crear, consultar y actualizar equipos por ID Rubitec. El recurso `/productos` funciona como alias de `/equipos`.
- Dar de baja un equipo sin borrar su historial.
- Registrar una salida o devolución por equipo, con cantidad fija de una unidad.
- Consultar stock físico de equipos activos en bodega y disponibilidad para alquiler por separado.
- Registrar pruebas técnicas, abrir pendientes y cerrarlos con una acción realizada.
- Conservar fecha, usuario, responsables y referencia de acta o memorando en los eventos.
- Validar los perfiles en el servidor: administración registra movimientos y el técnico gestiona fichas y revisiones.
- Mostrar errores, confirmaciones, estados de carga y diseño adaptable a escritorio y móvil.

### Reglas principales

1. Un ID Rubitec identifica un equipo: su cantidad es 1. No se admiten cantidades negativas, cero ni mayores que 1.
2. Una salida exige equipo activo, en bodega, listo y sin pendientes abiertos.
3. Una devolución exige que el equipo esté en poder de un cliente y que la empresa coincida con el alquiler vigente.
4. Devolverlo lo deja pendiente de revisión; no queda disponible automáticamente.
5. Cerrar un pendiente exige documentar la acción. Después se necesita otra revisión antes de entregar.
6. Editar la configuración registra el antes y después y exige una nueva revisión.
7. Todas las escrituras de un equipo toman un bloqueo de fila. Una edición también verifica la versión de la ficha.

## Estructura

| Ruta | Contenido |
| --- | --- |
| `backend/` | Proyecto Maven, API, entidades, seguridad y pruebas de integración |
| `frontend/` | Aplicación React, estilos y configuración de Vite/Vercel |
| `postman/` | Colección para probar el flujo y sus errores |
| `docs/` | Arquitectura, alcance, validación, despliegue y guion del video |
| `scripts/` | Verificación de reglas sin dependencias externas |

## Requisitos de ejecución

- JDK 21. Verificar con `java -version` y `javac -version`.
- Maven 3.6.3 o superior. Verificar con `mvn -version`.
- Node.js 22.12 o superior con npm. Verificar con `node -v` y `npm -v`.
- PostgreSQL para el entorno definitivo. El perfil `local` usa H2 en archivo para practicar sin instalar un servidor de base de datos.

Los comandos siguientes se ejecutan desde dos terminales, dentro de la carpeta del proyecto. Maven y npm necesitan conexión para descargar las dependencias la primera vez.

## Inicio rápido en Windows

### Preparación guiada en este PC

Se prepararon Java 21, Maven 3.10.2 y Node.js 24.22.3 con npm 11.19.1 como herramientas separadas del proyecto. `herramientas-locales.cmd` contiene sus rutas y está excluido de Git. Los binarios no se incluyen en el ZIP; ese archivo solo configura este equipo mientras dichas rutas existan. Node.js se descargó del sitio oficial y se comprobó su SHA-256.

Para abrir la carpeta en Visual Studio Code, abrir `RUBITEC.code-workspace`. Para comprobar el backend desde la sesión normal de Windows, ejecutar con doble clic `COMPROBAR_BACKEND.cmd`. Este archivo descarga dependencias y ejecuta `mvn verify`; todavía no inicia el servidor. El registro queda en `backend/target/verificacion-local.log`. `BUILD SUCCESS` confirma que se completaron tanto las pruebas como el empaquetado.

Las diez pruebas de integración pasaron localmente con H2 mediante `mvn test`; el resumen está en `docs/evidencias/pruebas_backend.json`. Después, GitHub Actions ejecutó `mvn -B verify` con PostgreSQL 16.16: diez pruebas aprobadas y JAR ejecutable generado. La evidencia de esa ejecución está en `docs/evidencias/github_actions.json`.

Para arrancar la API desde la sesión normal de Windows, ejecutar `INICIAR_BACKEND.cmd` y conservar su ventana abierta. La dirección de comprobación es `http://127.0.0.1:8080/api/health`. El archivo `backend/target/servidor-local.log` registra el arranque. El inicio por HTTP y las operaciones indicadas en el registro manual ya fueron verificados el 29 de noviembre de 2026.

### 1. Backend local

```powershell
cd backend
java ../scripts/PrepararAccesoLocal.java .
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

La API queda en `http://localhost:8080/api`. La comprobación pública de salud es `http://localhost:8080/api/health`.

El perfil `local` crea datos ficticios solo si la base está vacía. Incluye `RBT-00005` alquilado a MAB para practicar su devolución. Guarda los registros en `backend/data/`; reiniciar no borra los movimientos.

El lanzador genera claves aleatorias para `admin` y `tecnico` en el primer inicio y las muestra en su ventana. Las conserva en `backend/.env.local.properties`, excluido de Git, para reutilizarlas al reiniciar. No hay contraseñas fijas publicadas. Si arrancas desde la terminal, ejecuta primero el comando Java anterior. El perfil de producción exige variables propias y no importa ese archivo local.

### 2. Frontend

En este PC, ejecutar `INICIAR_FRONTEND.cmd` desde la misma carpeta que `INICIAR_BACKEND.cmd`. El lanzador comprueba Node.js y npm, crea `.env` a partir del ejemplo si no existe e instala las dependencias en la primera ejecución. Después inicia Vite en `http://localhost:5173`. Mantener abiertas las dos ventanas. Se comprobaron la instalación de dependencias, el inicio de Vite, la compilación y el flujo principal desde la interfaz con ambos perfiles de demostración.

Si se utiliza una instalación propia de Node.js, ejecutar en otra terminal:

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Abrir `http://localhost:5173`. Ingresar con una de las cuentas locales. La sesión se conserva en memoria y se cierra al recargar la página.

Se incluye `package-lock.json`, generado durante la instalación real de las dependencias. Usar `npm ci` para repetir esa instalación. La compilación con `npm run build` terminó correctamente con Vite 7.3.8; ese resultado todavía no acredita los flujos completos desde el navegador.

### 3. Recorrido de demostración

1. Ingresar como administración. Confirmar que `RBT-00005` está alquilado a MAB.
2. Ir a Movimientos, elegir devolución, seleccionar el equipo y registrar quién entrega y recibe.
3. Abrir su ficha. Debe estar en bodega y pendiente de revisión.
4. Salir e ingresar como técnico. Abrir un pendiente por falla de batería.
5. Comprobar que el equipo no está disponible para entregar.
6. Cerrar el pendiente documentando la reparación y registrar una revisión satisfactoria.
7. Ingresar como administración y registrar una nueva salida. El stock físico en bodega disminuye en una unidad.
8. Consultar el historial para ver toda la secuencia sin sobrescrituras.

## Conexión a PostgreSQL

Crear una base y un usuario. Configurar variables en la terminal que arrancará Java:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/rubitec'
$env:DB_USER = 'rubitec'
$env:DB_PASSWORD = 'TU_CLAVE_DE_BASE_DE_DATOS'
$env:ADMIN_PASSWORD = 'TU_CLAVE_ADMIN_DE_12_O_MAS'
$env:TECNICO_PASSWORD = 'TU_CLAVE_TECNICO_DE_12_O_MAS'
$env:CORS_ORIGINS = 'http://localhost:5173'
cd backend
mvn spring-boot:run
```

Usar contraseñas propias de 12 a 64 caracteres. El backend lee variables de entorno, no carga `backend/.env` automáticamente. `backend/.env.example` es una referencia de las variables necesarias. `ddl-auto=update` crea o ajusta el esquema para este MVP; una versión posterior debe incorporar migraciones versionadas y copias de seguridad.

## Pruebas

### API y transacciones

```powershell
cd backend
mvn verify
```

Las pruebas usan una base H2 aislada por defecto, nunca la base de trabajo. Para ejecutarlas contra una base PostgreSQL **exclusiva de pruebas**, configurar `TEST_DB_URL`, `TEST_DB_USER` y `TEST_DB_PASSWORD`. Su esquema se crea y elimina durante las pruebas. GitHub Actions ya verificó esta configuración con PostgreSQL 16.16 y compiló el frontend correctamente.

### Postman

Importar `postman/RUBITEC.postman_collection.json`. En las variables de la colección configurar `baseUrl`, `adminPassword` y `tecnicoPassword`. Con el perfil local, usar las claves que muestra el lanzador. Ejecutar las solicitudes en orden mediante Collection Runner. La colección genera un ID de prueba nuevo, verifica códigos HTTP y al terminar da de baja ese equipo de prueba. Ejecutarla sobre datos ficticios.

### Reglas sin Maven

Desde la raíz del proyecto:

```powershell
New-Item -ItemType Directory -Force .verificacion | Out-Null
javac --release 21 -encoding UTF-8 -d .verificacion backend/src/main/java/co/rubitec/inventario/ReglasInventario.java scripts/VerificarReglas.java
java -cp .verificacion VerificarReglas
```

Esta comprobación fue ejecutada y completó **155 verificaciones**. No sustituye la compilación de Spring Boot, las pruebas de API, el funcionamiento del navegador ni el despliegue.

## Documentación técnica

- [Rutas, modelo y diferencias frente al diseño](docs/ARQUITECTURA_Y_ALCANCE.md)
- [Pruebas y estado real de verificación](docs/PRUEBAS.md)
- [Publicación en GitHub, Render y Vercel](docs/DESPLIEGUE.md)
- [Guion del video de tres minutos](docs/GUION_VIDEO.md)
- [Comprobación del acceso local](docs/evidencias/acceso_local.md)

## Capturas y enlaces

Los registros de evidencias incluyen las pruebas locales de la API y del flujo desde React, además del resumen de integración en JSON. Los enlaces de producción permiten abrir la aplicación y consultar la salud de la API.

![Inventario de RUBITEC tras la salida del equipo RBT-00005 a MAB, con cero equipos en bodega y uno en alquiler](docs/evidencias/salida-alquiler-mab.png)

| Evidencia obligatoria | Estado |
| --- | --- |
| Repositorio GitHub público | [MachinaBR/rubitec-inventario](https://github.com/MachinaBR/rubitec-inventario) |
| URL del backend | [API en Render](https://rubitec-api.onrender.com) · [Comprobación de salud](https://rubitec-api.onrender.com/api/health) |
| URL del frontend | [Inventario técnico de RUBITEC](https://rubitec-inventario.vercel.app) |
| Capturas de funcionamiento | [Salida a MAB](docs/evidencias/salida-alquiler-mab.png) · [Devolución a bodega](docs/evidencias/devolucion-mab-stock.png) |
| Video con cámara y pantalla | Pendiente de grabar por el estudiante |
| PDF final | Documento de entrega separado; falta completar con evidencias reales |

## Retos, mejoras futuras y aprendizajes

Los retos de diseño fueron conservar la identidad de cada activo, separar ubicación de condición técnica y mantener el historial al actualizar datos. Se corrigieron problemas de autenticación, acceso a entidades relacionadas y CORS. Las pruebas automatizadas y las solicitudes reales ayudaron a identificar sus causas.

Mejoras previstas: gestión de usuarios persistentes, recuperación de acceso, migraciones, paginación, pruebas de rendimiento con 1.000 equipos, ranuras RAM, documentos adjuntos asociados a varios eventos y pruebas automáticas del navegador. La reflexión personal final debe escribirse con la experiencia real del estudiante al ejecutar y depurar el proyecto.

## Referencias

Spring. (s. f.). *Building a RESTful web service*. https://spring.io/guides/gs/rest-service/

Spring. (s. f.). *Spring Security*. Spring Boot. https://docs.spring.io/spring-boot/3.5/reference/web/spring-security.html

Spring. (s. f.). *Locking*. Spring Data JPA. https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html

Vite. (s. f.). *Getting started*. https://vite.dev/guide/

Render. (s. f.). *Docker on Render*. https://render.com/docs/docker

Vercel. (s. f.). *Vite on Vercel*. https://vercel.com/docs/frameworks/frontend/vite
