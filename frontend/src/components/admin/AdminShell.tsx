"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { SessionContext, type Session } from "@/hooks/useSession";
import { ROLE_LABELS } from "@/lib/format";
import { authApi } from "@/services/admin";
import type { Me } from "@/types";

const NAV: { href: string; label: string; permission?: string }[] = [
  { href: "/admin/dashboard", label: "Resumen" },
  { href: "/admin/pedidos", label: "Pedidos", permission: "ORDER_READ" },
  { href: "/admin/productos", label: "Productos", permission: "CATALOG_READ" },
  { href: "/admin/categorias", label: "Categorías", permission: "CATALOG_READ" },
  { href: "/admin/inventario", label: "Inventario", permission: "INVENTORY_READ" },
  { href: "/admin/usuarios", label: "Usuarios", permission: "USER_MANAGE" },
  { href: "/admin/auditoria", label: "Auditoría", permission: "AUDIT_READ" },
  { href: "/admin/configuracion", label: "Configuración" },
];

export function AdminShell({ children }: { children: React.ReactNode }) {
  const [me, setMe] = useState<Me | null>(null);
  const pathname = usePathname();
  const router = useRouter();

  const reload = useCallback(async () => {
    setMe(await authApi.me());
  }, []);

  useEffect(() => {
    authApi.me().then(setMe).catch(() => router.replace(`/admin/login?next=${encodeURIComponent(pathname)}`));
    // sólo al montar el panel
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const session = useMemo<Session | null>(() => me && {
    me,
    can: (p: string) => me.permissions.includes(p),
    reload,
  }, [me, reload]);

  async function logout() {
    await authApi.logout().catch(() => undefined);
    router.replace("/admin/login");
  }

  if (!session) {
    return <div className="login-page"><p className="muted">Cargando panel…</p></div>;
  }

  return (
    <SessionContext.Provider value={session}>
      <div className="admin-shell">
        <aside className="admin-side">
          <Link href="/" className="brand">Silver Store</Link>
          {NAV.filter((n) => !n.permission || session.can(n.permission)).map((n) => (
            <Link key={n.href} href={n.href} className={pathname.startsWith(n.href) ? "active" : ""}>{n.label}</Link>
          ))}
          <div className="who">
            <div style={{ color: "#fff" }}>{session.me.fullName}</div>
            <div>{session.me.roles.map((r) => ROLE_LABELS[r] ?? r).join(", ")}</div>
            <button className="btn btn-ghost btn-sm" style={{ color: "#c9ced5", paddingLeft: 0 }} onClick={logout}>
              Cerrar sesión
            </button>
          </div>
        </aside>
        <main className="admin-main">{children}</main>
      </div>
    </SessionContext.Provider>
  );
}
