"use client";

import Link from "next/link";
import { useState } from "react";
import { ErrorBox, Loading, Pagination, StockBadge } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { money } from "@/lib/format";
import { categoryApi, productApi } from "@/services/admin";

export default function ProductsPage() {
  const { can } = useSession();
  const [q, setQ] = useState("");
  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [active, setActive] = useState("");
  const [page, setPage] = useState(0);
  const { data: categories } = useAsync(() => categoryApi.list(), []);
  const { data, error, loading } = useAsync(
    () => productApi.list({ q: search, categoryId: categoryId ? Number(categoryId) : undefined,
      active: active === "" ? undefined : active === "true", page, size: 25 }),
    [search, categoryId, active, page]);

  return (
    <>
      <div className="page-head">
        <h1>Productos</h1>
        <div className="row">
          <a className="btn btn-outline" href="/api/v1/admin/products/export.csv">Exportar CSV</a>
          {can("PRODUCT_WRITE") && <Link className="btn" href="/admin/productos/nuevo">+ Nuevo producto</Link>}
        </div>
      </div>
      <form className="row" style={{ marginBottom: "1rem" }}
        onSubmit={(e) => { e.preventDefault(); setPage(0); setSearch(q); }}>
        <input className="grow" style={{ maxWidth: 320 }} placeholder="Buscar por nombre o SKU" value={q}
          onChange={(e) => setQ(e.target.value)} />
        <select style={{ width: 200 }} value={categoryId} onChange={(e) => { setPage(0); setCategoryId(e.target.value); }}>
          <option value="">Todas las categorías</option>
          {categories?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <select style={{ width: 160 }} value={active} onChange={(e) => { setPage(0); setActive(e.target.value); }}>
          <option value="">Todos</option>
          <option value="true">Publicados</option>
          <option value="false">Inactivos</option>
        </select>
        <button className="btn btn-outline">Buscar</button>
      </form>
      <ErrorBox error={error} />
      <Loading show={loading} />
      {data && (
        <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th></th><th>SKU</th><th>Producto</th><th>Categoría</th><th className="num">Precio</th>
                  <th className="num">Variantes</th><th className="num">Existencia</th><th>Disponible</th><th>Estado</th></tr>
              </thead>
              <tbody>
                {data.content.map((p) => (
                  <tr key={p.id}>
                    <td>
                      {p.imageUrl
                        // eslint-disable-next-line @next/next/no-img-element
                        ? <img className="thumb" src={p.imageUrl} alt="" />
                        : <div className="thumb" />}
                    </td>
                    <td><code>{p.sku}</code></td>
                    <td><Link href={`/admin/productos/${p.id}`}><strong>{p.name}</strong></Link></td>
                    <td>{p.categoryName}</td>
                    <td className="num">{money(p.basePrice)}</td>
                    <td className="num">{p.variantCount}</td>
                    <td className="num">{p.onHand}</td>
                    <td><StockBadge available={p.available} /></td>
                    <td>
                      {p.active ? <span className="badge badge-ok">Publicado</span> : <span className="badge">Inactivo</span>}
                      {p.featured && <span className="badge badge-info" style={{ marginLeft: 4 }}>Destacado</span>}
                    </td>
                  </tr>
                ))}
                {data.content.length === 0 && (
                  <tr><td colSpan={9} className="muted">Sin productos. Crea el primero con “Nuevo producto”.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onPage={setPage} />
        </>
      )}
    </>
  );
}
