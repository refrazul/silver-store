/** Cliente HTTP: rutas relativas a /api/v1 (mismo origen; Vite o Nginx reenvían al backend). */

export class ApiError extends Error {
  constructor(status, message, code, fieldErrors) {
    super(message)
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }
}

/** Se invoca ante un 401 en el panel; lo registra el router para redirigir al login. */
let onUnauthorized = null
export function setUnauthorizedHandler(fn) {
  onUnauthorized = fn
}

export async function api(path, { json, headers, ...rest } = {}) {
  const res = await fetch(`/api/v1${path}`, {
    ...rest,
    credentials: 'same-origin',
    headers: {
      Accept: 'application/json',
      ...(json !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...headers,
    },
    body: json !== undefined ? JSON.stringify(json) : rest.body,
  })

  if (res.status === 401 && onUnauthorized && !path.startsWith('/auth/login') && !path.startsWith('/auth/me')) {
    onUnauthorized()
  }
  if (!res.ok) {
    let detail = `Error ${res.status}`
    let code
    let errors
    try {
      const problem = await res.json()
      detail = problem.detail ?? detail
      code = problem.code
      errors = problem.errors
    } catch {
      /* respuesta sin cuerpo */
    }
    throw new ApiError(res.status, detail, code, errors)
  }
  if (res.status === 204) return undefined
  const text = await res.text()
  return text ? JSON.parse(text) : undefined
}

export function errorMessage(e) {
  if (e instanceof ApiError) {
    if (e.fieldErrors && Object.keys(e.fieldErrors).length > 0) {
      return `${e.message}: ${Object.entries(e.fieldErrors).map(([k, v]) => `${k} ${v}`).join(', ')}`
    }
    return e.message
  }
  return e instanceof Error ? e.message : 'Error inesperado'
}

export function qs(params) {
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') sp.set(k, String(v))
  })
  const s = sp.toString()
  return s ? `?${s}` : ''
}
