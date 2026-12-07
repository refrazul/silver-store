"use client";

import { useState } from "react";
import { ErrorBox } from "@/components/admin/ui";
import { errorMessage } from "@/lib/api";
import { MOVEMENT_LABELS } from "@/lib/format";
import { inventoryApi } from "@/services/admin";
import type { MovementType } from "@/types";

const TYPES: MovementType[] = ["PURCHASE", "RETURN", "ADJUSTMENT_IN", "ADJUSTMENT_OUT", "SALE", "INITIAL"];

/** Registro de entradas, salidas y ajustes. Los ajustes exigen motivo. */
export function MovementForm({ variantId, label, onDone }: { variantId: number; label: string; onDone: () => void }) {
  const [type, setType] = useState<MovementType>("PURCHASE");
  const [quantity, setQuantity] = useState("1");
  const [reason, setReason] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const reasonRequired = type === "ADJUSTMENT_IN" || type === "ADJUSTMENT_OUT";

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await inventoryApi.register({ variantId, type, quantity: Number(quantity), reason: reason || undefined });
      onDone();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="stack" onSubmit={submit}>
      <p className="muted small" style={{ margin: 0 }}>{label}</p>
      <label>Tipo de movimiento
        <select value={type} onChange={(e) => setType(e.target.value as MovementType)}>
          {TYPES.map((t) => <option key={t} value={t}>{MOVEMENT_LABELS[t]}</option>)}
        </select>
      </label>
      <label>Cantidad
        <input type="number" min="1" max="100000" required value={quantity} onChange={(e) => setQuantity(e.target.value)} />
      </label>
      <label>Motivo {reasonRequired ? "(obligatorio)" : "(opcional)"}
        <input maxLength={250} required={reasonRequired} value={reason} onChange={(e) => setReason(e.target.value)}
          placeholder={reasonRequired ? "Conteo físico, pieza dañada, extravío…" : "Factura, proveedor…"} />
      </label>
      <ErrorBox error={error} />
      <button className="btn" disabled={busy}>{busy ? "Registrando…" : "Registrar movimiento"}</button>
    </form>
  );
}
