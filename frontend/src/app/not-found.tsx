import Link from "next/link";

export default function NotFound() {
  return (
    <div className="container section stack" style={{ alignItems: "flex-start" }}>
      <h1>No encontramos esta página</h1>
      <p className="muted">Puede que la pieza ya no esté disponible.</p>
      <Link className="btn" href="/catalogo">Ir al catálogo</Link>
    </div>
  );
}
