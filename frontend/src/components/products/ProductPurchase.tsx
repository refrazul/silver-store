"use client";

import Link from "next/link";
import { useState } from "react";
import { useCart } from "@/hooks/useCart";
import { money } from "@/lib/format";
import type { PublicProduct } from "@/types";

/** Galería, selección de variante y "Agregar a mi lista". */
export function ProductPurchase({ product }: { product: PublicProduct }) {
  const { add } = useCart();
  const firstAvailable = product.variants.find((v) => v.available > 0) ?? product.variants[0];
  const [variantId, setVariantId] = useState<number | undefined>(firstAvailable?.id);
  const [quantity, setQuantity] = useState(1);
  const [image, setImage] = useState(0);
  const [added, setAdded] = useState(false);

  const variant = product.variants.find((v) => v.id === variantId);
  const single = product.variants.length === 1;
  const available = variant?.available ?? 0;

  function addToList() {
    if (!variant || available < 1) return;
    add({
      variantId: variant.id,
      productSlug: product.slug,
      productName: product.name,
      variantName: variant.name,
      unitPrice: variant.price,
      imageUrl: product.images[0]?.url,
      quantity,
      maxAvailable: available,
    });
    setAdded(true);
  }

  return (
    <div className="product-page">
      <div>
        <div className="gallery-main">
          {product.images.length > 0 ? (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={product.images[image].url} alt={product.images[image].altText ?? product.name} />
          ) : (
            <div className="placeholder-img" aria-hidden>✦</div>
          )}
        </div>
        {product.images.length > 1 && (
          <div className="gallery-thumbs">
            {product.images.map((img, i) => (
              <button key={img.url} className={i === image ? "active" : ""} onClick={() => setImage(i)}
                aria-label={`Ver imagen ${i + 1}`}>
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={img.url} alt="" />
              </button>
            ))}
          </div>
        )}
      </div>

      <div className="stack">
        <div>
          <div className="eyebrow">{product.categoryName}</div>
          <h1>{product.name}</h1>
          <div style={{ fontSize: "1.5rem" }}>{money(variant?.price ?? product.minPrice)}</div>
        </div>

        {!single && (
          <div className="stack" style={{ gap: "0.5rem" }}>
            <strong className="small">Elige una opción</strong>
            <div className="variant-options" role="radiogroup">
              {product.variants.map((v) => (
                <button key={v.id} type="button" role="radio" aria-checked={v.id === variantId}
                  className={`variant-option${v.id === variantId ? " selected" : ""}`}
                  disabled={v.available < 1}
                  onClick={() => { setVariantId(v.id); setQuantity(1); setAdded(false); }}>
                  {v.name}
                </button>
              ))}
            </div>
          </div>
        )}

        {available > 0 ? (
          <>
            <p className="small muted" style={{ margin: 0 }}>
              {available <= 2 ? `¡Últimas ${available} pieza(s)!` : "Disponible"}
            </p>
            <div className="row">
              <div className="qty" aria-label="Cantidad">
                <button type="button" onClick={() => setQuantity((q) => Math.max(1, q - 1))} aria-label="Menos">−</button>
                <span>{quantity}</span>
                <button type="button" onClick={() => setQuantity((q) => Math.min(available, q + 1))} aria-label="Más">+</button>
              </div>
              <button className="btn grow" onClick={addToList}>Agregar a mi lista</button>
            </div>
            {added && (
              <div className="alert alert-ok">
                Agregado. <Link href="/lista"><strong>Ver mi lista y enviar por WhatsApp →</strong></Link>
              </div>
            )}
          </>
        ) : (
          <div className="alert alert-info">Agotado por el momento. Escríbenos por WhatsApp para saber cuándo vuelve.</div>
        )}

        {product.description && <p style={{ whiteSpace: "pre-line" }}>{product.description}</p>}

        <dl className="specs">
          {product.material && (<><dt>Material</dt><dd>{product.material}</dd></>)}
          {product.finish && (<><dt>Acabado</dt><dd>{product.finish}</dd></>)}
          {product.weightGrams && (<><dt>Peso</dt><dd>{product.weightGrams} g</dd></>)}
          {variant?.size && (<><dt>Talla</dt><dd>{variant.size}</dd></>)}
          {variant?.model && (<><dt>Modelo</dt><dd>{variant.model}</dd></>)}
          <dt>Código</dt><dd>{product.sku}</dd>
        </dl>
      </div>
    </div>
  );
}
