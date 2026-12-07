"use client";

import Link from "next/link";
import { useState } from "react";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { date, money, STATUS_LABELS } from "@/lib/format";
import { orderApi } from "@/services/admin";
import type { OrderStatus } from "@/types";
import { ErrorBox, Forbidden, Loading, Pagination, StatusBadge } from "./ui";

const FILTERS: (OrderStatus | "")[] = ["", "PENDING", "CONFIRMED", "PREPARING", "READY", "COMPLETED", "CANCELLED", "EXPIRED"];

export function OrdersView({ initialStatus }: { initialStatus: OrderStatus | "" }) {
  const { can } = useSession();
  const [status, setStatus] = useState<OrderStatus | "">(initialStatus);
  const [q, setQ] = useState("");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const { data, error, loading } = useAsync(() => orderApi.list({ status, q: search, page, size: 25 }), [status, search, page]);

  if (!can("ORDER_READ")) return <Forbidden />;
  return (
    <>
      <div className="page-head"><h1>Pedidos</h1></div>
      <div className="chips" style={{ marginBottom: "1rem" }}>
        {FILTERS.map((s) => (
          <button key={s || "all"} className={`chip${status === s ? " active" : ""}`}
            onClick={() => { setPage(0); setStatus(s); }}>{s ? STATUS_LABELS[s] : "Todos"}</button>
        ))}
      </div>
      <form className="row" style={{ marginBottom: "1rem" }} onSubmit={(e) => { e.preventDefault(); setPage(0); setSearch(q); }}>
        <input style={{ maxWidth: 320 }} placeholder="Número, cliente o teléfono" value={q} onChange={(e) => setQ(e.target.value)} />
        <button className="btn btn-outline">Buscar</button>
      </form>
      <ErrorBox error={error} />
      <Loading show={loading} />
      {data && (
        <>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Pedido</th><th>Fecha</th><th>Cliente</th><th>Teléfono</th><th className="num">Total</th><th>Estado</th></tr></thead>
              <tbody>
                {data.content.map((o) => (
                  <tr key={o.id}>
                    <td><Link href={`/admin/pedidos/${o.id}`}><strong>{o.orderNumber}</strong></Link></td>
                    <td className="small">{date(o.createdAt)}</td>
                    <td>{o.customerName}</td>
                    <td className="small">{o.customerPhone}</td>
                    <td className="num">{money(o.total)}</td>
                    <td><StatusBadge status={o.status} /></td>
                  </tr>
                ))}
                {data.content.length === 0 && <tr><td colSpan={6} className="muted">Sin pedidos.</td></tr>}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onPage={setPage} />
        </>
      )}
    </>
  );
}
