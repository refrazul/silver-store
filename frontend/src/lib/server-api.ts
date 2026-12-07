import "server-only";
import type { Category, Page, ProductCard, PublicProduct, Store } from "@/types";

/** Llamadas del servidor de Next al backend (catálogo público, sin credenciales). */
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

async function get<T>(path: string): Promise<T | null> {
  try {
    const res = await fetch(`${BACKEND_URL}/api/v1${path}`, {
      headers: { Accept: "application/json" },
      cache: "no-store",
    });
    if (res.status === 404) return null;
    if (!res.ok) throw new Error(`Backend respondió ${res.status} en ${path}`);
    return (await res.json()) as T;
  } catch (e) {
    console.error("[catalogo]", e);
    return null;
  }
}

export const catalog = {
  store: () => get<Store>("/store"),
  categories: async () => (await get<Category[]>("/categories")) ?? [],
  category: (slug: string) => get<Category>(`/categories/${encodeURIComponent(slug)}`),
  materials: async () => (await get<string[]>("/products/materials")) ?? [],
  product: (slug: string) => get<PublicProduct>(`/products/${encodeURIComponent(slug)}`),
  products: async (params: Record<string, string | number | boolean | undefined>) => {
    const sp = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => v !== undefined && v !== "" && sp.set(k, String(v)));
    return (await get<Page<ProductCard>>(`/products?${sp}`)) ??
      { content: [], page: 0, size: 0, totalElements: 0, totalPages: 0 };
  },
};
