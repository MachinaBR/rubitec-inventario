let authorization = '';
const baseUrl = (import.meta.env.VITE_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');

export function setCredentials(user, password) {
  // Solo memoria: la contraseña no se guarda en localStorage ni sessionStorage.
  authorization = 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(`${user}:${password}`)));
}
export function clearCredentials() { authorization = ''; }

export async function request(route, { method = 'GET', body } = {}) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 20000);
  try {
    const response = await fetch(baseUrl + route, {
      method, signal: controller.signal, credentials: 'omit',
      headers: { Accept: 'application/json', Authorization: authorization, ...(body ? { 'Content-Type': 'application/json' } : {}) },
      ...(body ? { body: JSON.stringify(body) } : {}),
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      const campos = Array.isArray(data.errores) ? data.errores.map(e => e.campo).join(', ') : '';
      throw new Error((data.mensaje || `El servidor respondió ${response.status}.`) + (campos ? ` Campos: ${campos}.` : ''));
    }
    return data;
  } catch (error) {
    if (error.name === 'AbortError') throw new Error('La solicitud tardó demasiado. Actualiza y revisa el historial antes de repetir un registro.');
    if (error instanceof TypeError) throw new Error('No se pudo conectar con el servidor. Revisa que la API esté encendida y vuelve a actualizar.');
    throw error;
  } finally { clearTimeout(timeout); }
}
