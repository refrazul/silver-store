"use client";

import { useState } from "react";
import { ErrorBox, Loading } from "@/components/admin/ui";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { errorMessage } from "@/lib/api";
import { authApi, storeApi } from "@/services/admin";
import type { Store } from "@/types";

export default function SettingsPage() {
  const { can } = useSession();
  const { data, error, loading } = useAsync(() => storeApi.get(), []);
  return (
    <>
      <div className="page-head"><h1>Configuración</h1></div>
      <div className="stack" style={{ maxWidth: 760 }}>
        <PasswordForm />
        <ErrorBox error={error} />
        <Loading show={loading} />
        {data && <StoreForm store={data} editable={can("STORE_SETTINGS")} />}
      </div>
    </>
  );
}

function PasswordForm() {
  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [msg, setMsg] = useState<{ ok: boolean; text: string } | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    try {
      await authApi.changePassword(current, next);
      setMsg({ ok: true, text: "Contraseña actualizada." });
      setCurrent("");
      setNext("");
    } catch (err) {
      setMsg({ ok: false, text: errorMessage(err) });
    }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Mi contraseña</h3>
      <div className="form-grid">
        <label>Actual
          <input type="password" required autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} />
        </label>
        <label>Nueva (mín. 10)
          <input type="password" required minLength={10} autoComplete="new-password" value={next} onChange={(e) => setNext(e.target.value)} />
        </label>
      </div>
      {msg && <div className={`alert ${msg.ok ? "alert-ok" : "alert-error"}`}>{msg.text}</div>}
      <div><button className="btn">Cambiar contraseña</button></div>
    </form>
  );
}

function StoreForm({ store, editable }: { store: Store; editable: boolean }) {
  const [f, setF] = useState(store);
  const [msg, setMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const set = (k: keyof Store) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
    setF({ ...f, [k]: e.target.value });

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    try {
      setF(await storeApi.update({
        name: f.name, whatsappNumber: f.whatsappNumber ?? "", address: f.address, openingHours: f.openingHours,
        mapsUrl: f.mapsUrl, instagramUrl: f.instagramUrl, lowStockThreshold: Number(f.lowStockThreshold),
      }));
      setMsg({ ok: true, text: "Datos de la tienda guardados." });
    } catch (err) {
      setMsg({ ok: false, text: errorMessage(err) });
    }
  }

  return (
    <form className="card stack" onSubmit={submit}>
      <h3>Tienda</h3>
      <fieldset disabled={!editable} className="form-grid" style={{ border: "none", padding: 0, margin: 0 }}>
        <label>Nombre comercial<input required maxLength={150} value={f.name} onChange={set("name")} /></label>
        <label>WhatsApp Business
          <input pattern="[0-9]{10,15}" value={f.whatsappNumber ?? ""} onChange={set("whatsappNumber")} placeholder="5215512345678" />
          <span className="hint">Con lada de país, sólo dígitos. Recibe las solicitudes de pedido.</span>
        </label>
        <label className="field-full">Dirección<textarea maxLength={500} value={f.address ?? ""} onChange={set("address")} /></label>
        <label className="field-full">Horarios
          <textarea maxLength={500} value={f.openingHours ?? ""} onChange={set("openingHours")}
            placeholder={"Lun a Vie 10:00–19:00\nSáb 10:00–15:00"} />
        </label>
        <label>Enlace a mapa<input maxLength={500} type="url" value={f.mapsUrl ?? ""} onChange={set("mapsUrl")} /></label>
        <label>Instagram<input maxLength={300} type="url" value={f.instagramUrl ?? ""} onChange={set("instagramUrl")} /></label>
        <label>Umbral de existencia baja
          <input type="number" min="0" value={f.lowStockThreshold} onChange={set("lowStockThreshold")} />
        </label>
      </fieldset>
      {msg && <div className={`alert ${msg.ok ? "alert-ok" : "alert-error"}`}>{msg.text}</div>}
      {editable
        ? <div><button className="btn">Guardar</button></div>
        : <p className="hint">Sólo el propietario puede modificar estos datos.</p>}
    </form>
  );
}
