import Link from "next/link";
import { catalog } from "@/lib/server-api";
import { ProductGrid } from "./ProductCard";

type Params = { q?: string; category?: string; material?: string; sort?: string; page?: string };

function href(base: string, params: Params, change: Partial<Params>) {
  const merged = { ...params, ...change };
  const sp = new URLSearchParams();
  Object.entries(merged).forEach(([k, v]) => v && sp.set(k, v));
  const s = sp.toString();
  return s ? `${base}?${s}` : base;
}

/** Búsqueda y filtros del catálogo con formularios GET: funciona incluso sin JavaScript. */
export async function CatalogBrowser({ basePath, params, fixedCategory }: {
  basePath: string;
  params: Params;
  fixedCategory?: string;
}) {
  const page = Math.max(0, Number(params.page ?? 0) || 0);
  const category = fixedCategory ?? params.category;
  const [result, categories, materials] = await Promise.all([
    catalog.products({ q: params.q, category, material: params.material, sort: params.sort, page, size: 24 }),
    catalog.categories(),
    catalog.materials(),
  ]);

  return (
    <div className="catalog-layout">
      <aside className="filters stack">
        <form method="get" action={basePath} className="stack">
          <label>
            Buscar
            <input type="search" name="q" defaultValue={params.q} placeholder="Anillo, cadena, SKU…" />
          </label>
          {!fixedCategory && (
            <label>
              Categoría
              <select name="category" defaultValue={params.category ?? ""}>
                <option value="">Todas</option>
                {categories.map((c) => <option key={c.id} value={c.slug}>{c.name}</option>)}
              </select>
            </label>
          )}
          {materials.length > 0 && (
            <label>
              Material
              <select name="material" defaultValue={params.material ?? ""}>
                <option value="">Todos</option>
                {materials.map((m) => <option key={m} value={m}>{m}</option>)}
              </select>
            </label>
          )}
          <label>
            Ordenar
            <select name="sort" defaultValue={params.sort ?? ""}>
              <option value="">Destacados</option>
              <option value="price_asc">Precio: menor a mayor</option>
              <option value="price_desc">Precio: mayor a menor</option>
              <option value="name">Nombre</option>
            </select>
          </label>
          <button className="btn" type="submit">Aplicar</button>
          <Link href={basePath} className="small muted">Limpiar filtros</Link>
        </form>
      </aside>
      <section>
        <p className="muted small">{result.totalElements} pieza(s)</p>
        <ProductGrid products={result.content} />
        {result.totalPages > 1 && (
          <nav className="pagination" aria-label="Paginación">
            {page > 0 && <Link className="btn btn-outline btn-sm" href={href(basePath, params, { page: String(page - 1) })}>← Anterior</Link>}
            <span className="small muted">Página {page + 1} de {result.totalPages}</span>
            {page + 1 < result.totalPages && <Link className="btn btn-outline btn-sm" href={href(basePath, params, { page: String(page + 1) })}>Siguiente →</Link>}
          </nav>
        )}
      </section>
    </div>
  );
}
