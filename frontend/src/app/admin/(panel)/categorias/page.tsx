"use client";

import { useState } from "react";
import { ErrorBox, Loading, Modal } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { errorMessage } from "@/lib/api";
import { categoryApi } from "@/services/admin";
import type { Category } from "@/types";

export default function CategoriesPage() {
  const { can } = useSession();
  const { data, error, loading, reload } = useAsync(() => categoryApi.list(), []);
  const [editing, setEditing] = useState<Partial<Category> | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    if (!editing) return;
    setFormError(null);
    const body = { name: editing.name, slug: editing.slug, description: editing.description,
      parentId: editing.parentId || undefined, active: editing.active ?? true };
    try {
      if (editing.id) await categoryApi.update(editing.id, body); else await categoryApi.create(body);
      setEditing(null);
      await reload();
    } catch (err) {
      setFormError(errorMessage(err));
    }
  }

  async function remove(c: Category) {
    if (!confirm(`¿Eliminar la categoría ${c.name}?`)) return;
    setActionError(null);
    try { await categoryApi.remove(c.id); await reload(); } catch (e) { setActionError(errorMessage(e)); }
  }

  const canWrite = can("CATEGORY_WRITE");
  return (
    <>
      <div className="page-head">
        <h1>Categorías</h1>
        {canWrite && <button className="btn" onClick={() => setEditing({ active: true })}>+ Nueva categoría</button>}
      </div>
      <ErrorBox error={error ?? actionError} />
      <Loading show={loading} />
      {data && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Nombre</th><th>Slug</th><th>Categoría madre</th><th>Estado</th><th></th></tr></thead>
            <tbody>
              {data.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong>{c.description && <div className="small muted">{c.description}</div>}</td>
                  <td><code>{c.slug}</code></td>
                  <td>{data.find((p) => p.id === c.parentId)?.name ?? "—"}</td>
                  <td>{c.active ? <span className="badge badge-ok">Activa</span> : <span className="badge">Inactiva</span>}</td>
                  <td>
                    {canWrite && (
                      <div className="row">
                        <button className="btn btn-ghost btn-sm" onClick={() => setEditing(c)}>Editar</button>
                        <button className="btn btn-ghost btn-sm" onClick={() => remove(c)} aria-label="Eliminar">✕</button>
                      </div>
                    )}
                  </td>
                </tr>
              ))}
              {data.length === 0 && <tr><td colSpan={5} className="muted">Sugerencia: Anillos, Aretes, Collares, Pulseras, Dijes.</td></tr>}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={editing !== null} onClose={() => setEditing(null)} title={editing?.id ? "Editar categoría" : "Nueva categoría"}>
        {editing && (
          <form className="stack" onSubmit={save}>
            <label>Nombre<input required maxLength={120} value={editing.name ?? ""}
              onChange={(e) => setEditing({ ...editing, name: e.target.value })} /></label>
            <label>Slug (URL)<input maxLength={140} pattern="[a-z0-9]+(-[a-z0-9]+)*" value={editing.slug ?? ""}
              placeholder="Se genera del nombre" onChange={(e) => setEditing({ ...editing, slug: e.target.value })} /></label>
            <label>Categoría madre
              <select value={editing.parentId ?? ""} onChange={(e) => setEditing({ ...editing, parentId: e.target.value ? Number(e.target.value) : undefined })}>
                <option value="">Ninguna</option>
                {data?.filter((c) => c.id !== editing.id).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </label>
            <label>Descripción<textarea maxLength={2000} value={editing.description ?? ""}
              onChange={(e) => setEditing({ ...editing, description: e.target.value })} /></label>
            <label className="inline"><input type="checkbox" checked={editing.active ?? true}
              onChange={(e) => setEditing({ ...editing, active: e.target.checked })} /> Activa</label>
            <ErrorBox error={formError} />
            <button className="btn">Guardar</button>
          </form>
        )}
      </Modal>
    </>
  );
}
