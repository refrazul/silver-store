"use client";

import { useState } from "react";
import { errorMessage } from "@/lib/api";
import type { VariantInput } from "@/services/admin";
import type { Variant } from "@/types";
import { ErrorBox } from "./ui";

export function VariantForm({ initial, suggestedSku, canSetStock, onSubmit }: {
  initial?: Variant;
  suggestedSku: string;
  canSetStock: boolean;
  onSubmit: (v: VariantInput) => Promise<void>;
}) {
  const [f, setF] = useState({
    sku: initial?.sku ?? suggestedSku,
    variantName: initial?.variantName ?? "",
    size: initial?.size ?? "",
    model: initial?.model ?? "",
    finish: initial?.finish ?? "",
    price: initial?.price?.toString() ?? "",
    active: initial?.active ?? true,
    initialStock: "0",
  });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setF({ ...f, [k]: e.target.type === "checkbox" ? e.target.checked : e.target.value });

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await onSubmit({
        sku: f.sku, variantName: f.variantName, size: f.size, model: f.model, finish: f.finish,
        price: f.price === "" ? null : Number(f.price), active: f.active,
        initialStock: !initial && canSetStock ? Number(f.initialStock || 0) : undefined,
      });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="stack" onSubmit={submit}>
      <div className="form-grid">
        <label>SKU<input required maxLength={100} pattern="[A-Za-z0-9._\-]+" value={f.sku} onChange={set("sku")} /></label>
        <label>Talla / longitud<input maxLength={50} value={f.size} onChange={set("size")} placeholder="7, 45 cm…" /></label>
        <label>Modelo<input maxLength={80} value={f.model} onChange={set("model")} /></label>
        <label>Acabado<input maxLength={80} value={f.finish} onChange={set("finish")} /></label>
        <label>Nombre visible
          <input maxLength={120} value={f.variantName} onChange={set("variantName")} placeholder="Automático" />
          <span className="hint">Si lo dejas vacío: “Talla 7 · Corazón · Brillante”.</span>
        </label>
        <label>Precio propio (MXN)
          <input type="number" min="0" step="0.01" value={f.price} onChange={set("price")} placeholder="Precio base" />
        </label>
        {!initial && canSetStock && (
          <label>Existencia inicial<input type="number" min="0" max="100000" value={f.initialStock} onChange={set("initialStock")} /></label>
        )}
      </div>
      <label className="inline"><input type="checkbox" checked={f.active} onChange={set("active")} /> Activa</label>
      {initial && <p className="hint">La existencia se modifica desde “Movimiento”, nunca editando la cantidad.</p>}
      <ErrorBox error={error} />
      <button className="btn" disabled={busy}>{busy ? "Guardando…" : initial ? "Guardar variante" : "Agregar variante"}</button>
    </form>
  );
}
