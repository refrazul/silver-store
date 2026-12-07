import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { CatalogBrowser } from "@/components/catalog/CatalogBrowser";
import { catalog } from "@/lib/server-api";

export const dynamic = "force-dynamic";

export async function generateMetadata({ params }: PageProps<"/categorias/[slug]">): Promise<Metadata> {
  const { slug } = await params;
  const category = await catalog.category(slug);
  if (!category) return { title: "Categoría no encontrada" };
  return {
    title: category.name,
    description: category.description ?? `${category.name} de plata.`,
    alternates: { canonical: `/categorias/${slug}` },
  };
}

export default async function CategoryPage({ params, searchParams }: PageProps<"/categorias/[slug]">) {
  const { slug } = await params;
  const category = await catalog.category(slug);
  if (!category) notFound();
  const sp = await searchParams;
  const query = Object.fromEntries(Object.entries(sp).map(([k, v]) => [k, Array.isArray(v) ? v[0] : v]));
  return (
    <div className="container section">
      <h1>{category.name}</h1>
      {category.description && <p className="muted">{category.description}</p>}
      <CatalogBrowser basePath={`/categorias/${slug}`} params={query} fixedCategory={slug} />
    </div>
  );
}
