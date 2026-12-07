"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { errorMessage } from "@/lib/api";
import { authApi } from "@/services/admin";

export function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const [login, setLogin] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await authApi.login(login, password);
      const next = params.get("next");
      router.replace(next && next.startsWith("/admin") && !next.startsWith("//") ? next : "/admin/dashboard");
    } catch (err) {
      setError(errorMessage(err));
      setBusy(false);
    }
  }

  return (
    <form className="card login-card stack" onSubmit={submit}>
      <div>
        <div className="brand">Silver Store</div>
        <p className="muted small">Panel administrativo</p>
      </div>
      <label>Usuario o correo
        <input required autoComplete="username" value={login} onChange={(e) => setLogin(e.target.value)} />
      </label>
      <label>Contraseña
        <input required type="password" autoComplete="current-password" value={password}
          onChange={(e) => setPassword(e.target.value)} />
      </label>
      {error && <div className="alert alert-error" role="alert">{error}</div>}
      <button className="btn btn-block" disabled={busy}>{busy ? "Entrando…" : "Entrar"}</button>
    </form>
  );
}
