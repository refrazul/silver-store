/** Cliente para el navegador: llamadas relativas a /api (reenviadas al backend por Next). */

export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
    public code?: string,
    public fieldErrors?: Record<string, string>,
  ) {
    super(message);
  }
}

export async function api<T>(path: string, init: RequestInit & { json?: unknown } = {}): Promise<T> {
  const { json, headers, ...rest } = init;
  const res = await fetch(`/api/v1${path}`, {
    ...rest,
    credentials: "same-origin",
    headers: {
      Accept: "application/json",
      ...(json !== undefined ? { "Content-Type": "application/json" } : {}),
      ...headers,
    },
    body: json !== undefined ? JSON.stringify(json) : rest.body,
  });

  if (res.status === 401 && typeof window !== "undefined" && window.location.pathname.startsWith("/admin")
      && !path.startsWith("/auth/login")) {
    // Sesión vencida fuera de un componente: recarga completa hacia el login.
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination
    window.location.href = `/admin/login?next=${encodeURIComponent(window.location.pathname)}`;
  }
  if (!res.ok) {
    let detail = `Error ${res.status}`;
    let code: string | undefined;
    let errors: Record<string, string> | undefined;
    try {
      const problem = await res.json();
      detail = problem.detail ?? detail;
      code = problem.code;
      errors = problem.errors;
    } catch {
      /* respuesta sin cuerpo */
    }
    throw new ApiError(res.status, detail, code, errors);
  }
  if (res.status === 204) return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.fieldErrors && Object.keys(e.fieldErrors).length > 0) {
      return `${e.message}: ${Object.entries(e.fieldErrors).map(([k, v]) => `${k} ${v}`).join(", ")}`;
    }
    return e.message;
  }
  return e instanceof Error ? e.message : "Error inesperado";
}

export function qs(params: Record<string, string | number | boolean | undefined | null>): string {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") sp.set(k, String(v));
  });
  const s = sp.toString();
  return s ? `?${s}` : "";
}
