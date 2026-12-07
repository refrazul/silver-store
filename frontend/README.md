# Silver Store — Frontend

Next.js 16 (App Router) + TypeScript. Catálogo público, "Mi lista" con pedido por WhatsApp y panel administrativo.

```bash
npm install
npm run dev          # http://localhost:3000 (requiere el backend en http://localhost:8080)
npm run lint
npm run build
```

| Variable      | Uso                                                                  | Defecto                 |
|---------------|----------------------------------------------------------------------|-------------------------|
| `BACKEND_URL` | Backend para los rewrites `/api` y `/media` y el render del servidor | `http://localhost:8080` |
| `SITE_URL`    | URL pública (metadatos, sitemap, robots)                             | `http://localhost:3000` |

El navegador sólo habla con este servidor: `/api/*` y `/media/*` se reenvían al backend, así la cookie de sesión
(httpOnly, SameSite=Strict) es del mismo origen. `src/proxy.ts` redirige al login si no hay sesión; la autorización
real la aplica el backend en cada petición.

Estructura: `src/app/(storefront)` tienda pública · `src/app/admin` panel · `src/components` · `src/services`
(llamadas del panel) · `src/lib` (cliente API, formato) · `src/hooks` · `src/types`.
