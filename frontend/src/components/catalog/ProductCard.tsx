import Link from "next/link";
import type { ProductCard as Card } from "@/types";
import { priceRange } from "@/lib/format";

export function ProductCard({ product }: { product: Card }) {
  return (
    <Link href={`/producto/${product.slug}`} className="product-card">
      <div className="img">
        {product.imageUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img src={product.imageUrl} alt={product.imageAlt ?? product.name} loading="lazy" />
        ) : (
          <div className="placeholder-img" aria-hidden>✦</div>
        )}
        {!product.available && <span className="badge sold-out">Agotado</span>}
      </div>
      <span className="muted small">{product.categoryName}{product.material ? ` · ${product.material}` : ""}</span>
      <span className="name">{product.name}</span>
      <span className="price">{priceRange(product.minPrice, product.maxPrice)}</span>
    </Link>
  );
}

export function ProductGrid({ products }: { products: Card[] }) {
  if (products.length === 0) {
    return <p className="muted">No encontramos piezas con esos criterios.</p>;
  }
  return (
    <div className="product-grid">
      {products.map((p) => <ProductCard key={p.slug} product={p} />)}
    </div>
  );
}
