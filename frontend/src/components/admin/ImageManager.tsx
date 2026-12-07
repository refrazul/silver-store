"use client";

import { useState } from "react";
import { errorMessage } from "@/lib/api";
import { productApi } from "@/services/admin";
import type { ProductImage } from "@/types";
import { ErrorBox } from "./ui";

const MAX_BYTES = 5 * 1024 * 1024;
const TYPES = ["image/jpeg", "image/png", "image/webp"];

export function ImageManager({ productId, productName, images, canEdit, onChange }: {
  productId: number; productName: string; images: ProductImage[]; canEdit: boolean; onChange: () => void;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function upload(files: FileList | null) {
    if (!files) return;
    setBusy(true);
    setError(null);
    try {
      for (const file of Array.from(files)) {
        if (!TYPES.includes(file.type)) throw new Error(`${file.name}: usa JPG, PNG o WebP`);
        if (file.size > MAX_BYTES) throw new Error(`${file.name}: máximo 5 MB`);
        await productApi.uploadImage(productId, file, productName);
      }
      onChange();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  async function act(fn: () => Promise<unknown>) {
    setError(null);
    try { await fn(); onChange(); } catch (e) { setError(errorMessage(e)); }
  }

  return (
    <div className="stack">
      {canEdit && (
        <label className="card" style={{ cursor: "pointer", borderStyle: "dashed", boxShadow: "none" }}>
          {busy ? "Subiendo…" : "Agregar fotografías (JPG, PNG o WebP, máx. 5 MB)"}
          <input type="file" accept={TYPES.join(",")} multiple disabled={busy} className="sr-only"
            onChange={(e) => { upload(e.target.files); e.target.value = ""; }} />
          <span className="hint">Estándar: fondo neutro, imagen principal + detalle + referencia de escala.</span>
        </label>
      )}
      <ErrorBox error={error} />
      <div className="image-grid">
        {images.map((img) => (
          <div key={img.id} className="image-tile">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={img.url} alt={img.altText ?? ""} />
            <div className="row">
              {img.primary ? <span className="badge badge-ok">Principal</span> : canEdit && (
                <button className="btn btn-ghost btn-sm" onClick={() => act(() => productApi.setPrimaryImage(productId, img.id))}>
                  Hacer principal
                </button>
              )}
              {canEdit && (
                <button className="btn btn-ghost btn-sm" aria-label="Eliminar imagen"
                  onClick={() => confirm("¿Eliminar esta imagen?") && act(() => productApi.removeImage(productId, img.id))}>
                  ✕
                </button>
              )}
            </div>
          </div>
        ))}
        {images.length === 0 && <p className="muted small">Sin fotografías.</p>}
      </div>
    </div>
  );
}
