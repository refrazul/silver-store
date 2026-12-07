import type { MetadataRoute } from "next";
import { catalog } from "@/lib/server-api";

export const dynamic = "force-dynamic";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const site = process.env.SITE_URL ?? "http://localhost:3000";
  const [categories, products] = await Promise.all([catalog.categories(), catalog.products({ size: 100 })]);
  return [
    { url: `${site}/`, changeFrequency: "daily", priority: 1 },
    { url: `${site}/catalogo`, changeFrequency: "daily", priority: 0.9 },
    ...categories.map((c) => ({ url: `${site}/categorias/${c.slug}`, priority: 0.8 })),
    ...products.content.map((p) => ({ url: `${site}/producto/${p.slug}`, priority: 0.7 })),
  ];
}
