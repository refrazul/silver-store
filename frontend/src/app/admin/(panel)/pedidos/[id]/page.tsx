"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { ErrorBox, Loading, StatusBadge } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { errorMessage } from "@/lib/api";
import { date, money } from "@/lib/format";
import { orderApi } from "@/services/admin";
import type { Order } from "@/types";

const ACTIONS: Record<string, { label: string; action: "confirm" | "prepare" | "ready" | "complete"; hint: string }> = {
  CONFIRMED: { label: "Confirmar y apartar", action: "confirm", hint: "Verifica disponibilidad y reserva las piezas." },
  PREPARING: { label: "Marcar en preparación", action: "prepare", hint: "" },
  READY: { label: "Listo para recoger", action: "ready", hint: "Avisa al cliente por WhatsApp." },
  COMPLETED: { label: "Registrar entrega", action: "complete", hint: "Registra la salida definitiva del inventario." },
};

export default function OrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const orderId = Number(id);
  const { can } = useSession();
  const { data: order, error, loading, setData } = useAsync(() => orderApi.get(orderId), [orderId]);
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [notes, setNotes] = useState<string | null>(null);

  async function run(fn: () => Promise<Order>) {
    setBusy(true);
    setActionError(null);
    try { setData(await fn()); } catch (e) { setActionError(errorMessage(e)); } finally { setBusy(false); }
  }

  if (loading && !order) return <Loading show />;
  if (!order) return <ErrorBox error={error ?? "Pedido no encontrado"} />;
  const canWrite = can("ORDER_WRITE");

  return (
    <>
      <div className="page-head">
        <div>
          <Link href="/admin/pedidos" className="small muted">← Pedidos</Link>
          <h1 style={{ marginTop: "0.25rem" }}>{order.orderNumber}</h1>
          <div className="row small"><StatusBadge status={order.status} /><span>Creado {date(order.createdAt)}</span></div>
        </div>
        {order.customerWhatsappUrl && (
          <a className="btn btn-whatsapp" href={order.customerWhatsappUrl} target="_blank" rel="noopener noreferrer">
            Avisar al cliente por WhatsApp
          </a>
        )}
      </div>
      <ErrorBox error={actionError} />

      <div className="product-page" style={{ paddingTop: 0 }}>
        <div className="stack">
          <div className="table-wrap">
            <table>
              <thead><tr><th>Producto</th><th>SKU</th><th className="num">Cant.</th><th className="num">Precio</th><th className="num">Importe</th></tr></thead>
              <tbody>
                {order.items.map((i) => (
                  <tr key={i.id}>
                    <td>
                      {i.productName}
                      {i.variantDescription && i.variantDescription !== "Única" && <div className="small muted">{i.variantDescription}</div>}
                    </td>
                    <td><code>{i.sku}</code></td>
                    <td className="num">{i.quantity}</td>
                    <td className="num">{money(i.unitPrice)}</td>
                    <td className="num">{money(i.lineTotal)}</td>
                  </tr>
                ))}
                <tr><td colSpan={4} className="num"><strong>Total</strong></td><td className="num"><strong>{money(order.total)}</strong></td></tr>
              </tbody>
            </table>
          </div>
          <p className="small muted">Precios congelados al momento de la solicitud.</p>

          {canWrite && order.availableActions.length > 0 && (
            <div className="card stack">
              <strong>Siguiente paso</strong>
              <div className="row">
                {order.availableActions.filter((a) => a !== "CANCELLED").map((a) => (
                  <button key={a} className="btn" disabled={busy} title={ACTIONS[a]?.hint}
                    onClick={() => run(() => orderApi.action(orderId, ACTIONS[a].action))}>{ACTIONS[a]?.label ?? a}</button>
                ))}
                {order.availableActions.includes("CANCELLED") && (
                  <button className="btn btn-danger" disabled={busy} onClick={() => {
                    const reason = prompt("Motivo de cancelación (opcional):");
                    if (reason !== null) run(() => orderApi.cancel(orderId, reason));
                  }}>Cancelar pedido</button>
                )}
              </div>
              {order.status === "PENDING" && <p className="hint">Las solicitudes pendientes no apartan inventario hasta confirmarse.</p>}
            </div>
          )}
        </div>

        <div className="stack">
          <div className="card">
            <h3>Cliente</h3>
            <p style={{ margin: 0 }}><strong>{order.customerName}</strong></p>
            <p className="small">{order.customerPhone}</p>
            {order.customerNotes && <p className="small" style={{ whiteSpace: "pre-line" }}>“{order.customerNotes}”</p>}
          </div>
          <div className="card small">
            <dl className="specs">
              <dt>Confirmado</dt><dd>{date(order.confirmedAt)}</dd>
              <dt>Entregado</dt><dd>{date(order.completedAt)}</dd>
              <dt>Actualizado</dt><dd>{date(order.updatedAt)}</dd>
              {order.cancellationReason && (<><dt>Motivo</dt><dd>{order.cancellationReason}</dd></>)}
            </dl>
          </div>
          {canWrite && (
            <form className="card stack" onSubmit={(e) => { e.preventDefault(); run(() => orderApi.notes(orderId, notes ?? "")); }}>
              <label>Notas internas
                <textarea maxLength={2000} value={notes ?? order.internalNotes ?? ""} onChange={(e) => setNotes(e.target.value)} />
              </label>
              <button className="btn btn-outline btn-sm" disabled={busy}>Guardar notas</button>
            </form>
          )}
        </div>
      </div>
    </>
  );
}
