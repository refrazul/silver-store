"use client";

import { useState } from "react";
import { errorMessage } from "@/lib/api";
import type { ProductInput } from "@/services/admin";
import type { Category, ProductDetail } from "@/types";
import { ErrorBox } from "./ui";

export function ProductForm({ initial, categories, canSetStock, onSubmit, submitLabel }: {
  initial?: ProductDetail;
  categories: Category[];
  canSetStock: boolean;
  onSubmit: (input: ProductInput) => Promise<void>;
  submitLabel: string;
}) {
  const isNew = !initial;
  const [f, setF] = useState({
    categoryId: initial?.categoryId ?? categories[0]?.id ?? 0,
    sku: initial?.sku ?? "",
    name: initial?.name ?? "",
    slug: initial?.slug ?? "",
    description: initial?.description ?? "",
    material: initial?.material ?? "Plata 925",
    finish: initial?.finish ?? "",
    supplier: initial?.supplier ?? "",
    weightGrams: initial?.weightGrams?.toString() ?? "",
    basePrice: initial?.basePrice?.toString() ?? "",
    active: initial?.active ?? true,
    featured: initial?.featured ?? false,
    hasVariants: false,
    initialStock: "1",
  });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
    setF({ ...f, [k]: e.target.type === "checkbox" ? (e.target as HTMLInputElement).checked : e.target.value });

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await onSubmit({
        categoryId: Number(f.categoryId),
        sku: f.sku,
        name: f.name,
        slug: isNew ? undefined : f.slug,
        description: f.description,
        material: f.material,
        finish: f.finish,
        supplier: f.supplier,
        weightGrams: f.weightGrams ? Number(f.weightGrams) : null,
        basePrice: Number(f.basePrice),
        active: f.active,
        featured: f.featured,
        defaultVariant: isNew && !f.hasVariants
          ? { initialStock: canSetStock ? Number(f.initialStock || 0) : 0 } : null,
      });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  if (categories.length === 0) {
    return <div className="alert alert-info">Primero crea al menos una categoría.</div>;
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <div className="form-grid">
        <label>Código (SKU)
          <input required maxLength={80} pattern="[A-Za-z0-9._\-]+" value={f.sku} onChange={set("sku")} placeholder="ANI-0001" />
        </label>
        <label className="field-full">Nombre comercial
          <input required maxLength={180} value={f.name} onChange={set("name")} placeholder="Anillo corazón" />
        </label>
        <label>Categoría
          <select value={f.categoryId} onChange={set("categoryId")}>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}{c.active ? "" : " (inactiva)"}</option>)}
          </select>
        </label>
        <label>Precio de venta (MXN)
          <input required type="number" min="0" step="0.01" value={f.basePrice} onChange={set("basePrice")} />
        </label>
        <label>Material
          <input maxLength={80} value={f.material} onChange={set("material")} placeholder="Plata 925" />
        </label>
        <label>Acabado
          <input maxLength={80} value={f.finish} onChange={set("finish")} placeholder="Brillante" />
        </label>
        <label>Peso (g)
          <input type="number" min="0.001" step="0.001" value={f.weightGrams} onChange={set("weightGrams")} />
        </label>
        <label>Marca / proveedor
          <input maxLength={120} value={f.supplier} onChange={set("supplier")} />
        </label>
        {!isNew && (
          <label>Slug (URL)
            <input maxLength={200} pattern="[a-z0-9]+(-[a-z0-9]+)*" value={f.slug} onChange={set("slug")} />
          </label>
        )}
        <label className="field-full">Descripción
          <textarea maxLength={5000} value={f.description} onChange={set("description")}
            placeholder="Características verificadas: medidas, piedra, cierre…" />
        </label>
        <label className="inline"><input type="checkbox" checked={f.active} onChange={set("active")} /> Publicado en el catálogo</label>
        <label className="inline"><input type="checkbox" checked={f.featured} onChange={set("featured")} /> Destacado</label>
      </div>

      {isNew && (
        <div className="card" style={{ background: "#fbfaf8", boxShadow: "none" }}>
          <label className="inline">
            <input type="checkbox" checked={f.hasVariants} onChange={set("hasVariants")} />
            Este producto tiene variantes (tallas, modelos o acabados)
          </label>
          {f.hasVariants ? (
            <p className="hint" style={{ marginTop: "0.5rem" }}>Después de guardar podrás agregar cada variante con su SKU y existencia.</p>
          ) : canSetStock ? (
            <label style={{ marginTop: "0.75rem", maxWidth: 220 }}>Existencia inicial
              <input type="number" min="0" max="100000" value={f.initialStock} onChange={set("initialStock")} />
              <span className="hint">Se registra como movimiento &quot;Existencia inicial&quot;.</span>
            </label>
          ) : (
            <p className="hint" style={{ marginTop: "0.5rem" }}>Se creará la variante única sin existencia (requiere permiso de inventario).</p>
          )}
        </div>
      )}

      <ErrorBox error={error} />
      <div className="row"><button className="btn" disabled={busy}>{busy ? "Guardando…" : submitLabel}</button></div>
    </form>
  );
}
