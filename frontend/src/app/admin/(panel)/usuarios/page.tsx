"use client";

import { useState } from "react";
import { ErrorBox, Forbidden, Loading, Modal } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { errorMessage } from "@/lib/api";
import { date, ROLE_LABELS } from "@/lib/format";
import { userApi } from "@/services/admin";
import type { User } from "@/types";

type Form = { id?: number; username: string; email: string; fullName: string; password: string; active: boolean; roles: string[] };
const EMPTY: Form = { username: "", email: "", fullName: "", password: "", active: true, roles: [] };

export default function UsersPage() {
  const { me, can } = useSession();
  const users = useAsync(() => userApi.list(), []);
  const roles = useAsync(() => userApi.roles(), []);
  const [form, setForm] = useState<Form | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  if (!can("USER_MANAGE")) return <Forbidden />;
  const privileged = can("USER_MANAGE_PRIVILEGED");

  function edit(u: User) {
    setFormError(null);
    setForm({ id: u.id, username: u.username, email: u.email, fullName: u.fullName, password: "", active: u.active, roles: u.roles });
  }

  async function save(e: React.FormEvent) {
    e.preventDefault();
    if (!form) return;
    setFormError(null);
    try {
      if (form.id) {
        await userApi.update(form.id, { email: form.email, fullName: form.fullName, active: form.active, roles: form.roles });
      } else {
        await userApi.create({ username: form.username, email: form.email, fullName: form.fullName, password: form.password, roles: form.roles });
      }
      setForm(null);
      await users.reload();
    } catch (err) {
      setFormError(errorMessage(err));
    }
  }

  async function resetPassword(u: User) {
    const pwd = prompt(`Nueva contraseña para ${u.username} (mínimo 10 caracteres):`);
    if (!pwd) return;
    try {
      await userApi.resetPassword(u.id, pwd);
      setNotice(`Contraseña de ${u.username} actualizada.`);
    } catch (e) {
      setNotice(errorMessage(e));
    }
  }

  return (
    <>
      <div className="page-head">
        <h1>Usuarios</h1>
        <button className="btn" onClick={() => { setFormError(null); setForm({ ...EMPTY }); }}>+ Nuevo usuario</button>
      </div>
      <p className="muted small">Cada persona debe tener su propia cuenta: todas las operaciones quedan registradas a su nombre.</p>
      {notice && <div className="alert alert-info">{notice}</div>}
      <ErrorBox error={users.error} />
      <Loading show={users.loading} />
      {users.data && (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Nombre</th><th>Usuario</th><th>Roles</th><th>Último acceso</th><th>Estado</th><th></th></tr></thead>
            <tbody>
              {users.data.map((u) => (
                <tr key={u.id}>
                  <td><strong>{u.fullName}</strong><div className="small muted">{u.email}</div></td>
                  <td><code>{u.username}</code></td>
                  <td>{u.roles.map((r) => <span key={r} className="badge badge-info" style={{ marginRight: 4 }}>{ROLE_LABELS[r] ?? r}</span>)}</td>
                  <td className="small">{date(u.lastLoginAt)}</td>
                  <td>
                    {u.active ? <span className="badge badge-ok">Activo</span> : <span className="badge">Inactivo</span>}
                    {u.locked && <span className="badge badge-danger" style={{ marginLeft: 4 }}>Bloqueado</span>}
                  </td>
                  <td>
                    <div className="row" style={{ flexWrap: "nowrap" }}>
                      <button className="btn btn-ghost btn-sm" onClick={() => edit(u)}>Editar</button>
                      <button className="btn btn-ghost btn-sm" onClick={() => resetPassword(u)}>Contraseña</button>
                      {u.locked && (
                        <button className="btn btn-ghost btn-sm" onClick={async () => { await userApi.unlock(u.id); await users.reload(); }}>
                          Desbloquear
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={form !== null} onClose={() => setForm(null)} title={form?.id ? "Editar usuario" : "Nuevo usuario"}>
        {form && (
          <form className="stack" onSubmit={save}>
            {!form.id && (
              <label>Usuario
                <input required minLength={3} maxLength={100} pattern="[a-zA-Z0-9._\-]+" value={form.username}
                  onChange={(e) => setForm({ ...form, username: e.target.value })} />
              </label>
            )}
            <label>Nombre completo
              <input required maxLength={150} value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </label>
            <label>Correo
              <input required type="email" maxLength={150} value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </label>
            {!form.id && (
              <label>Contraseña inicial
                <input required type="password" minLength={10} maxLength={200} value={form.password} autoComplete="new-password"
                  onChange={(e) => setForm({ ...form, password: e.target.value })} />
              </label>
            )}
            <fieldset className="stack" style={{ border: "1px solid var(--line)", borderRadius: 8, gap: "0.4rem" }}>
              <legend className="small">Roles</legend>
              {roles.data?.map((r) => {
                const disabled = (r.name === "OWNER" || r.name === "MANAGER") && !privileged;
                return (
                  <label key={r.id} className="inline" title={r.permissions.join(", ")}>
                    <input type="checkbox" disabled={disabled} checked={form.roles.includes(r.name)}
                      onChange={(e) => setForm({ ...form, roles: e.target.checked
                        ? [...form.roles, r.name] : form.roles.filter((x) => x !== r.name) })} />
                    <span><strong>{ROLE_LABELS[r.name] ?? r.name}</strong> <span className="muted small">— {r.description}</span></span>
                  </label>
                );
              })}
            </fieldset>
            {form.id && form.id !== me.id && (
              <label className="inline">
                <input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
                Cuenta activa
              </label>
            )}
            <ErrorBox error={formError} />
            <button className="btn" disabled={form.roles.length === 0}>Guardar</button>
          </form>
        )}
      </Modal>
    </>
  );
}
