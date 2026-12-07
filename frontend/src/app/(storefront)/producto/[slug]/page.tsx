import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ProductPurchase } from "@/components/products/ProductPurchase";
import { catalog } from "@/lib/server-api";

export const dynamic = "force-dynamic";

export async function generateMetadata({ params }: PageProps<"/producto/[slug]">): Promise<Metadata> {
  const { slug } = await params;
  const product = await catalog.product(slug);
  if (!product) return { title: "Producto no encontrado" };
  const description = product.description?.slice(0, 160) ?? `${product.name} — ${product.material ?? "plata"}.`;
  return {
    title: product.name,
    description,
    alternates: { canonical: `/producto/${slug}` },
    openGraph: { title: product.name, description, images: product.images.slice(0, 1).map((i) => i.url) },
  };
}

export default async function ProductPage({ params }: PageProps<"/producto/[slug]">) {
  const { slug } = await params;
  const product = await catalog.product(slug);
  if (!product) notFound();

  const jsonLd = {
    "@context": "https://schema.org",
    "@type": "Product",
    name: product.name,
    sku: product.sku,
    description: product.description,
    material: product.material,
    image: product.images.map((i) => i.url),
    offers: {
      "@type": "AggregateOffer",
      priceCurrency: "MXN",
      lowPrice: product.minPrice,
      highPrice: product.maxPrice,
      availability: product.variants.some((v) => v.available > 0)
        ? "https://schema.org/InStock" : "https://schema.org/OutOfStock",
    },
  };

  return (
    <div className="container">
      <nav className="breadcrumbs" aria-label="Ruta">
        <Link href="/">Inicio</Link> / <Link href={`/categorias/${product.categorySlug}`}>{product.categoryName}</Link> / {product.name}
      </nav>
      <ProductPurchase product={product} />
      <script type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd).replace(/</g, "\\u003c") }} />
    </div>
  );
}
