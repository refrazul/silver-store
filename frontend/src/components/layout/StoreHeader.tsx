import Link from "next/link";
import type { Category } from "@/types";
import { CartLink } from "./CartLink";

export function StoreHeader({ storeName, categories }: { storeName: string; categories: Category[] }) {
  return (
    <header className="site-header">
      <div className="container">
        <Link href="/" className="brand">{storeName}</Link>
        <nav className="nav" aria-label="Categorías">
          <Link href="/catalogo">Catálogo</Link>
          {categories.filter((c) => !c.parentId).slice(0, 5).map((c) => (
            <Link key={c.id} href={`/categorias/${c.slug}`}>{c.name}</Link>
          ))}
        </nav>
        <CartLink />
      </div>
    </header>
  );
}
