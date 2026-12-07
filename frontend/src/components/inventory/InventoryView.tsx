"use client";

import Link from "next/link";
import { useState } from "react";
import { ErrorBox, Forbidden, Loading, Modal, Pagination, StockBadge } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { date, MOVEMENT_LABELS } from "@/lib/format";
import { inventoryApi } from "@/services/admin";
import type { InventoryRow } from "@/types";
import { MovementForm } from "./MovementForm";

export function InventoryView({ initialLowStock }: { initialLowStock: boolean }) {
  const { can } = useSession();
  const [tab, setTab] = useState<"stock" | "history">("stock");
  const [q, setQ] = useState("");
  const [search, setSearch] = useState("");
  const [lowStock, setLowStock] = useState(initialLowStock);
  const [page, setPage] = useState(0);
  const [historyPage, setHistoryPage] = useState(0);
  const [historyVariant, setHistoryVariant] = useState<InventoryRow | null>(null);
  const [movementFor, setMovementFor] = useState<InventoryRow | null>(null);

  const stock = useAsync(() => inventoryApi.list({ q: search, lowStock, page, size: 50 }), [search, lowStock, page]);
  const history = useAsync(
    () => inventoryApi.movements({ variantId: historyVariant?.variantId, page: historyPage, size: 50 }),
    [historyVariant, historyPage]);

  if (!can("INVENTORY_READ")) return <Forbidden />;

  return (
    <>
      <div className="page-head"><h1>Inventario</h1></div>
      <p className="muted small">
        Disponible = existencia − reservado. Las existencias sólo cambian mediante movimientos registrados;
        las correcciones se hacen con un ajuste compensatorio.
      </p>
      <div className="tabs">
        <button className={tab === "stock" ? "active" : ""} onClick={() => setTab("stock")}>Existencias</button>
        <button className={tab === "history" ? "active" : ""} onClick={() => setTab("history")}>
          Historial{historyVariant ? `: ${historyVariant.sku}` : ""}
        </button>
      </div>

      {tab === "stock" && (
        <>
          <form className="row" style={{ marginBottom: "1rem" }} onSubmit={(e) => { e.preventDefault(); setPage(0); setSearch(q); }}>
            <input style={{ maxWidth: 320 }} placeholder="Buscar producto o SKU" value={q} onChange={(e) => setQ(e.target.value)} />
            <label className="inline"><input type="checkbox" checked={lowStock}
              onChange={(e) => { setPage(0); setLowStock(e.target.checked); }} /> Sólo existencias bajas</label>
            <button className="btn btn-outline">Buscar</button>
          </form>
          <ErrorBox error={stock.error} />
          <Loading show={stock.loading} />
          {stock.data && (
            <>
              <div className="table-wrap">
                <table>
                  <thead><tr><th>SKU</th><th>Producto</th><th>Variante</th><th className="num">Existencia</th>
                    <th className="num">Reservado</th><th>Disponible</th><th></th></tr></thead>
                  <tbody>
                    {stock.data.content.map((r) => (
                      <tr key={r.variantId} style={{ opacity: r.variantActive && r.productActive ? 1 : 0.55 }}>
                        <td><code>{r.sku}</code></td>
                        <td><Link href={`/admin/productos/${r.productId}`}>{r.productName}</Link></td>
                        <td>{r.variantName}</td>
                        <td className="num">{r.onHand}</td>
                        <td className="num">{r.reserved}</td>
                        <td><StockBadge available={r.onHand - r.reserved} /></td>
                        <td>
                          <div className="row" style={{ flexWrap: "nowrap" }}>
                            {can("INVENTORY_WRITE") && (
                              <button className="btn btn-outline btn-sm" onClick={() => setMovementFor(r)}>Movimiento</button>
                            )}
                            <button className="btn btn-ghost btn-sm"
                              onClick={() => { setHistoryVariant(r); setHistoryPage(0); setTab("history"); }}>Historial</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                    {stock.data.content.length === 0 && <tr><td colSpan={7} className="muted">Sin resultados.</td></tr>}
                  </tbody>
                </table>
              </div>
              <Pagination page={stock.data} onPage={setPage} />
            </>
          )}
        </>
      )}

      {tab === "history" && (
        <>
          {historyVariant && (
            <div className="row" style={{ marginBottom: "1rem" }}>
              <span>Mostrando {historyVariant.sku} · {historyVariant.productName}</span>
              <button className="btn btn-ghost btn-sm" onClick={() => { setHistoryVariant(null); setHistoryPage(0); }}>Ver todo</button>
            </div>
          )}
          <ErrorBox error={history.error} />
          {history.data && (
            <>
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Fecha</th><th>SKU</th><th>Producto</th><th>Movimiento</th><th className="num">Cantidad</th>
                    <th className="num">Saldo</th><th>Motivo / referencia</th><th>Usuario</th></tr></thead>
                  <tbody>
                    {history.data.content.map((m) => {
                      const out = m.type === "SALE" || m.type === "ADJUSTMENT_OUT";
                      return (
                        <tr key={m.id}>
                          <td className="small">{date(m.createdAt)}</td>
                          <td><code>{m.sku}</code></td>
                          <td>{m.productName}<div className="small muted">{m.variantName}</div></td>
                          <td>{MOVEMENT_LABELS[m.type] ?? m.type}</td>
                          <td className="num" style={{ color: out ? "var(--danger)" : "var(--ok)" }}>{out ? "−" : "+"}{m.quantity}</td>
                          <td className="num">{m.balanceAfter}</td>
                          <td className="small">
                            {m.reason}
                            {m.referenceType === "ORDER" && m.referenceId && (
                              <Link href={`/admin/pedidos/${m.referenceId}`}>Pedido #{m.referenceId}</Link>
                            )}
                          </td>
                          <td className="small">{m.userName ?? "—"}</td>
                        </tr>
                      );
                    })}
                    {history.data.content.length === 0 && <tr><td colSpan={8} className="muted">Sin movimientos.</td></tr>}
                  </tbody>
                </table>
              </div>
              <Pagination page={history.data} onPage={setHistoryPage} />
            </>
          )}
        </>
      )}

      <Modal open={movementFor !== null} onClose={() => setMovementFor(null)} title="Movimiento de inventario">
        {movementFor && (
          <MovementForm variantId={movementFor.variantId}
            label={`${movementFor.sku} · ${movementFor.productName} (${movementFor.variantName}) — existencia ${movementFor.onHand}, reservado ${movementFor.reserved}`}
            onDone={async () => { setMovementFor(null); await stock.reload(); await history.reload(); }} />
        )}
      </Modal>
    </>
  );
}
