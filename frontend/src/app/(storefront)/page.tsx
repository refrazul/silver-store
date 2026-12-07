import Link from "next/link";
import { ProductGrid } from "@/components/catalog/ProductCard";
import { catalog } from "@/lib/server-api";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  const [store, categories, featured, latest] = await Promise.all([
    catalog.store(),
    catalog.categories(),
    catalog.products({ featured: true, size: 8 }),
    catalog.products({ sort: "", size: 8 }),
  ]);
  const showcase = featured.content.length > 0 ? featured.content : latest.content;

  return (
    <>
      <section className="hero">
        <div className="container">
          <div className="eyebrow">Plata 925 · Piezas seleccionadas</div>
          <h1>Joyería de plata para cada momento</h1>
          <p>Anillos, aretes, collares y pulseras. Elige tus piezas, envía tu solicitud por WhatsApp y recógelas en tienda.</p>
          <div className="row">
            <Link className="btn" href="/catalogo">Ver catálogo</Link>
            <a className="btn btn-outline" href="#ubicacion">Ubicación y horarios</a>
          </div>
        </div>
      </section>

      {categories.length > 0 && (
        <section className="section">
          <div className="container">
            <h2>Categorías</h2>
            <div className="chips">
              {categories.map((c) => <Link key={c.id} className="chip" href={`/categorias/${c.slug}`}>{c.name}</Link>)}
            </div>
          </div>
        </section>
      )}

      <section className="section" style={{ paddingTop: 0 }}>
        <div className="container">
          <div className="row between">
            <h2>{featured.content.length > 0 ? "Destacados" : "Novedades"}</h2>
            <Link href="/catalogo" className="small">Ver todo →</Link>
          </div>
          {showcase.length > 0 ? <ProductGrid products={showcase} /> : (
            <p className="muted">Estamos preparando el catálogo{store ? ` de ${store.name}` : ""}. ¡Vuelve pronto!</p>
          )}
        </div>
      </section>

      <section className="section" style={{ background: "#f1efeb" }}>
        <div className="container">
          <h2>¿Cómo comprar?</h2>
          <div className="form-grid">
            <div><h3>1. Elige</h3><p className="muted">Agrega a tu lista las piezas, tallas y modelos que te gusten.</p></div>
            <div><h3>2. Envía</h3><p className="muted">Manda tu solicitud por WhatsApp con un solo clic.</p></div>
            <div><h3>3. Recoge</h3><p className="muted">Confirmamos disponibilidad, apartamos tus piezas y te avisamos cuando estén listas.</p></div>
          </div>
        </div>
      </section>
    </>
  );
}
