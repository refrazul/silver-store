"use client";

import Link from "next/link";
import { ErrorBox, Loading } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { dashboardApi } from "@/services/admin";

export default function DashboardPage() {
  const { me, can } = useSession();
  const { data, error, loading } = useAsync(() => dashboardApi.get(), []);

  return (
    <>
      <div className="page-head">
        <h1>Hola, {me.fullName.split(" ")[0]}</h1>
        {can("PRODUCT_WRITE") && <Link className="btn" href="/admin/productos/nuevo">+ Nuevo producto</Link>}
      </div>
      <ErrorBox error={error} />
      <Loading show={loading} />
      {data && (
        <div className="stack">
          <div className="stat-grid">
            <Link href="/admin/pedidos?status=PENDING" className="stat">
              <div className="value">{data.pendingOrders}</div><div className="label">Solicitudes por confirmar</div>
            </Link>
            <Link href="/admin/pedidos?status=CONFIRMED" className="stat">
              <div className="value">{data.confirmedOrders}</div><div className="label">Pedidos apartados</div>
            </Link>
            <Link href="/admin/pedidos?status=READY" className="stat">
              <div className="value">{data.readyOrders}</div><div className="label">Listos para recoger</div>
            </Link>
          </div>
          <div className="stat-grid">
            <div className="stat"><div className="value">{data.activeProducts}</div><div className="label">Productos activos</div></div>
            <div className="stat"><div className="value">{data.activeVariants}</div><div className="label">Variantes activas</div></div>
            <div className="stat"><div className="value">{data.totalUnits}</div><div className="label">Piezas en existencia</div></div>
            <Link href="/admin/inventario?lowStock=1" className="stat">
              <div className="value" style={{ color: data.lowStockVariants > 0 ? "var(--warn)" : undefined }}>
                {data.lowStockVariants}
              </div>
              <div className="label">Variantes con existencia baja</div>
            </Link>
          </div>
          {data.activeProducts === 0 && (
            <div className="alert alert-info">
              Primer paso: crea las categorías y registra tus primeros 30–50 productos con sus variantes y existencias.
              Consulta la guía de captura en <code>docs/user-guide</code>.
            </div>
          )}
        </div>
      )}
    </>
  );
}
