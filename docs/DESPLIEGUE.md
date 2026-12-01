# Publicación del proyecto

La rama `main` del [repositorio público](https://github.com/MachinaBR/rubitec-inventario) contiene el código de la web y de la API. La [ejecución de GitHub Actions](https://github.com/MachinaBR/rubitec-inventario/actions/runs/46303878781) aprobó las diez pruebas de API con PostgreSQL 16.16, el empaquetado JAR y la compilación de React. Render aloja la API y Vercel sirve la web pública.

## 1. GitHub

El repositorio del proyecto es https://github.com/MachinaBR/rubitec-inventario. Conservar backend, frontend, docs, postman, scripts y .github. La revisión de los archivos preparados para Git confirmó que los archivos .env, datos locales, cachés, dependencias y rutas locales de herramientas están excluidos por .gitignore.

Si se inicializa desde cero:

```powershell
git init
git add .
git commit -m "feat: implementar inventario técnico de Rubitec"
git branch -M main
```

El remoto origin utiliza https://github.com/MachinaBR/rubitec-inventario.git. Los commits temáticos se registran con las fechas reales de la preparación y se apoyan en el commit inicial creado por GitHub. Los próximos cambios deben describir el trabajo realizado.

GitHub Actions verifica la API en un contenedor PostgreSQL 16 temporal y compila React. La contraseña de pruebas se genera durante cada ejecución, se oculta en los registros y se transmite mediante GITHUB_ENV. El contenedor escucha en 127.0.0.1 del runner y se elimina al terminar. El frontend usa Node.js 24 y npm ci con el package-lock.json; el backend usa Java 21. El workflow utiliza actions/checkout v7, actions/setup-java v6 y actions/setup-node v7, con permiso de lectura del repositorio. Ambos trabajos ya terminaron correctamente; el resultado está en evidencias/github_actions.json.

## 2. PostgreSQL y backend en Render

Crear una base PostgreSQL y un servicio web conectado al repositorio. Elegir Docker y establecer `backend/Dockerfile` como archivo de construcción y `backend` como contexto. El contenedor ejecuta pruebas antes de empaquetar y arranca el JAR con Java 21. Configurar `/api/health` como comprobación de salud.

| Variable de Render | Valor |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://HOST:5432/BASE` suministrados por la base |
| `DB_USER` / `DB_PASSWORD` | Credenciales reales de PostgreSQL |
| `ADMIN_USER` / `ADMIN_PASSWORD` | Cuenta de administración propia |
| `TECNICO_USER` / `TECNICO_PASSWORD` | Cuenta técnica propia |
| `CORS_ORIGINS` | Origen HTTPS exacto del frontend, sin ruta ni barra final |
| `DEMO_DATA` | `false`; `true` solo para una demostración con información ficticia |

Si el proveedor exige TLS, añadir su configuración requerida a la URL JDBC. La contraseña se configura por separado. No pegar una URL `postgresql://usuario:clave@...` como `DB_URL`: esta aplicación espera el formato JDBC. No habilitar el perfil `local` en el despliegue.

El servicio público está en https://rubitec-api.onrender.com. El 30 de noviembre de 2026, la consulta desde el navegador a [la ruta de salud](https://rubitec-api.onrender.com/api/health) devolvió `{"estado":"UP","servicio":"rubitec-api"}`. La verificación del inventario requiere además una consulta autenticada.

## 3. Frontend en Vercel

Vercel publicó la rama `main` de `MachinaBR/rubitec-inventario` con **Root Directory** en `frontend` y **Application Preset** en `Vite`. El 30 de noviembre de 2026, [la web de producción](https://rubitec-inventario.vercel.app) respondió con HTTP 200 y el título «RUBITEC | Inventario técnico».

Con esa configuración Vercel usa `frontend/vercel.json`, ejecuta `npm run build` y publica `dist`. Si se importa el repositorio completo con la raíz `./`, el archivo `vercel.json` de la raíz compila la misma aplicación y publica `frontend/dist`.

La compilación de producción toma `VITE_API_URL=https://rubitec-api.onrender.com/api` de `frontend/.env.production`. Si se traslada la API, se puede configurar la nueva dirección en las variables de entorno del proyecto en Vercel y volver a desplegar. Los valores con el prefijo `VITE_` son públicos.

El Blueprint de Render fija `CORS_ORIGINS` en `https://rubitec-inventario.vercel.app`. Para comprobar la integración después de la sincronización, la solicitud previa `OPTIONS /api/sesion` debe devolver ese mismo origen en `Access-Control-Allow-Origin`. Una solicitud `GET /api/sesion` sin credenciales debe recibir HTTP 401. El acceso a las fichas y los movimientos se prueba desde la web con una cuenta de producción.

## 4. Evidencias reales

El README reúne los tres enlaces públicos. Para el informe y el video, capturar el inventario, una salida y su devolución, el stock resultante, una respuesta de error y el historial tras ingresar con la cuenta correspondiente.

## Referencias

GitHub. (s. f.). *Building and testing Node.js*. GitHub Docs. https://docs.github.com/en/actions/tutorials/build-and-test-code/nodejs

GitHub Actions. (s. f.-a). *Checkout* [Repositorio de código]. GitHub. https://github.com/actions/checkout

GitHub Actions. (s. f.-b). *Setup Java* [Repositorio de código]. GitHub. https://github.com/actions/setup-java

GitHub Actions. (s. f.-c). *Setup Node* [Repositorio de código]. GitHub. https://github.com/actions/setup-node

Render. (s. f.). *Docker on Render*. https://render.com/docs/docker

Vercel. (s. f.). *Vite on Vercel*. https://vercel.com/docs/frameworks/frontend/vite
