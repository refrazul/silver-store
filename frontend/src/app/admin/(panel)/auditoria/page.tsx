"use client";

import { useState } from "react";
import { ErrorBox, Forbidden, Loading, Pagination } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { date } from "@/lib/format";
import { auditApi, userApi } from "@/services/admin";

const ENTITIES = ["", "PRODUCT", "VARIANT", "CATEGORY", "ORDER", "USER", "STORE"];

export default function AuditPage() {
  const { can } = useSession();
  const [entityType, setEntityType] = useState("");
  const [page, setPage] = useState(0);
  const canSeeUsers = can("USER_MANAGE");
  const { data, error, loading } = useAsync(() => auditApi.list({ entityType, page }), [entityType, page]);
  const users = useAsync(() => (canSeeUsers ? userApi.list() : Promise.resolve([])), [canSeeUsers]);
  if (!can("AUDIT_READ")) return <Forbidden />;
  const userName = (id?: number) => users.data?.find((u) => u.id === id)?.fullName ?? (id ? `#${id}` : "Sistema / cliente");

  return (
    <>
      <div className="page-head">
        <h1>Auditoría</h1>
        <select style={{ width: 200 }} value={entityType} onChange={(e) => { setPage(0); setEntityType(e.target.value); }}>
          {ENTITIES.map((e) => <option key={e} value={e}>{e || "Todas las entidades"}</option>)}
        </select>
      </div>
      <ErrorBox error={error} />
      <Loading show={loading} />
      {data && (
        <>
          <div className="table-wrap">
            <table>
              <thead><tr><th>Fecha</th><th>Usuario</th><th>Acción</th><th>Entidad</th><th>Detalle</th></tr></thead>
              <tbody>
                {data.content.map((a) => (
                  <tr key={a.id}>
                    <td className="small">{date(a.createdAt)}</td>
                    <td>{userName(a.userId)}</td>
                    <td><code>{a.action}</code></td>
                    <td className="small">{a.entityType} {a.entityId ? `#${a.entityId}` : ""}</td>
                    <td className="small"><code>{a.details ? JSON.stringify(a.details) : ""}</code></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onPage={setPage} />
        </>
      )}
    </>
  );
}
