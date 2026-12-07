import type { Metadata } from "next";
import { CatalogBrowser } from "@/components/catalog/CatalogBrowser";

export const dynamic = "force-dynamic";
export const metadata: Metadata = { title: "Catálogo", description: "Catálogo de joyería y accesorios de plata." };

export default async function CatalogPage({ searchParams }: PageProps<"/catalogo">) {
  const sp = await searchParams;
  const params = Object.fromEntries(Object.entries(sp).map(([k, v]) => [k, Array.isArray(v) ? v[0] : v]));
  return (
    <div className="container section">
      <h1>Catálogo</h1>
      <CatalogBrowser basePath="/catalogo" params={params} />
    </div>
  );
}
