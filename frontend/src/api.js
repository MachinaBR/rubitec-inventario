let authorization = '';
const baseUrl = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');
const tiempoEsperaMs = 120_000;

export function setCredentials(user, password) {
  // Solo memoria: la contraseña no se guarda en localStorage ni sessionStorage.
  authorization = 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(`${user}:${password}`)));
}
export function clearCredentials() { authorization = ''; }

function siguientePaso(route, method, body) {
  if (route === '/sesion') return 'Vuelve a intentar el ingreso.';
  if (method === 'GET' || method === 'HEAD') return 'Vuelve a consultar cuando el servidor responda.';
  if (method === 'POST' && route === '/equipos' && body?.idRubitec) {
    return `Actualiza el inventario y busca ${body.idRubitec} antes de volver a guardar la ficha.`;
  }
  return 'Actualiza el inventario y revisa el historial del equipo antes de repetir la operación.';
}

export async function request(route, { method = 'GET', body } = {}) {
  method = method.toUpperCase();
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), tiempoEsperaMs);
  try {
    const response = await fetch(baseUrl + route, {
      method, signal: controller.signal, credentials: 'omit',
      headers: {
        Accept: 'application/json',
        ...(authorization && route !== '/health' ? { Authorization: authorization } : {}),
        ...(body ? { 'Content-Type': 'application/json' } : {}),
      },
      ...(body ? { body: JSON.stringify(body) } : {}),
    });
    if (!response.ok) {
      const data = await response.json().catch(() => null);
      const campos = Array.isArray(data?.errores) ? data.errores.map(e => e.campo).join(', ') : '';
      const mensaje = data?.mensaje || `El servidor respondió ${response.status}.`;
      const indicacion = response.status >= 500 ? ' ' + siguientePaso(route, method, body) : '';
      throw new Error(mensaje + (campos ? ` Campos: ${campos}.` : '') + indicacion);
    }
    if (response.status === 204 || method === 'HEAD') return null;
    return await response.json();
  } catch (error) {
    let motivo;
    if (error.name === 'AbortError') motivo = 'El servidor tardó más de dos minutos en responder.';
    else if (error instanceof TypeError || error instanceof SyntaxError) motivo = 'No se pudo recibir una respuesta válida del servidor.';
    else throw error;
    throw new Error(`${motivo} ${siguientePaso(route, method, body)}`);
  } finally { clearTimeout(timeout); }
}
