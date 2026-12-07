# Silver Store — frontend

SPA en **Vue 3 + JavaScript** con **Pinia** (estado), **Vue Router** y **Vite**. Contiene la tienda pública y el
panel administrativo.

```bash
npm install
npm run dev       # http://localhost:3000 — reenvía /api, /media, /sitemap.xml y /robots.txt a http://localhost:8080
npm run lint
npm run build     # genera dist/
npm run preview   # sirve dist/ con el mismo proxy
```

Otra URL de backend en desarrollo: `BACKEND_URL=http://otro-host:8080 npm run dev`.

## Estructura

```
src/
  main.js                 createApp + Pinia + Router
  router/index.js         rutas, guardia de sesión/permisos, título por ruta, 401 → login
  stores/                 auth (sesión y permisos) · cart ("Mi lista" en localStorage) · shop (tienda y categorías)
  services/               catalog.js (API pública) · admin.js (API del panel, subida de fotos con URL prefirmada)
  lib/                    api.js (fetch + errores RFC 7807) · format.js · seo.js (meta, canonical, JSON-LD)
  composables/useAsync.js carga con estado (data / error / loading / reload)
  components/ui           ErrorBox, PaginationBar, StatusBadge, StockBadge, ModalDialog
  components/store        StoreLayout, ProductGrid, CatalogBrowser
  components/admin        AdminLayout, ProductForm, VariantForm, ImageManager, MovementForm
  views/store             Inicio, Catálogo, Categoría, Producto, Mi lista
  views/admin             Login, Resumen, Productos, Categorías, Inventario, Pedidos, Usuarios, Auditoría, Configuración
nginx/default.conf.template   Nginx del contenedor: SPA + proxy al backend (BACKEND_URL)
```

## Sesión

El backend emite una cookie `httpOnly` + `SameSite=Strict`; el frontend nunca ve el token. Por eso todo se sirve en el
mismo origen: Vite (desarrollo) o el Nginx del contenedor (producción) reenvían `/api` y `/media` al backend.
La guardia del router consulta `/api/v1/auth/me` y oculta las secciones sin permiso; el backend vuelve a validar
cada permiso en cada petición.

## SEO

Al ser SPA, cada vista fija título, descripción, canonical y `og:*` (`lib/seo.js`); la ficha de producto agrega JSON-LD
`Product`. `sitemap.xml` y `robots.txt` los genera el backend con el catálogo publicado (`SITE_URL`).
