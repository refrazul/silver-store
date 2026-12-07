"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useState } from "react";
import { ImageManager } from "@/components/admin/ImageManager";
import { ProductForm } from "@/components/admin/ProductForm";
import { ErrorBox, Loading, Modal, StockBadge } from "@/components/admin/ui";
import { VariantForm } from "@/components/admin/VariantForm";
import { MovementForm } from "@/components/inventory/MovementForm";
import { useAsync } from "@/hooks/useAsync";
import { useSession } from "@/hooks/useSession";
import { errorMessage } from "@/lib/api";
import { money } from "@/lib/format";
import { categoryApi, productApi } from "@/services/admin";
import type { Variant } from "@/types";

export default function EditProductPage() {
  const { id } = useParams<{ id: string }>();
  const productId = Number(id);
  const router = useRouter();
  const { can } = useSession();
  const [tab, setTab] = useState<"variants" | "images" | "data">("variants");
  const [variantModal, setVariantModal] = useState<{ open: boolean; variant?: Variant }>({ open: false });
  const [movementFor, setMovementFor] = useState<Variant | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  const { data: product, error, loading, reload } = useAsync(() => productApi.get(productId), [productId]);
  const { data: categories } = useAsync(() => categoryApi.list(), []);

  if (loading && !product) return <Loading show />;
  if (!product) return <ErrorBox error={error ?? "Producto no encontrado"} />;

  const canWrite = can("PRODUCT_WRITE");
  const totalOnHand = product.variants.reduce((s, v) => s + v.onHand, 0);
  const totalAvailable = product.variants.reduce((s, v) => s + v.available, 0);

  async function removeVariant(v: Variant) {
    if (!confirm(`¿Eliminar la variante ${v.sku}? Si tiene historial, desactívala en su lugar.`)) return;
    setActionError(null);
    try { await productApi.removeVariant(productId, v.id); await reload(); } catch (e) { setActionError(errorMessage(e)); }
  }

  async function removeProduct() {
    if (!confirm("¿Eliminar el producto? Sólo es posible si nunca tuvo movimientos ni pedidos.")) return;
    setActionError(null);
    try { await productApi.remove(productId); router.push("/admin/productos"); } catch (e) { setActionError(errorMessage(e)); }
  }

  const nextSku = `${product.sku}-${String(product.variants.length + 1).padStart(2, "0")}`;

  return (
    <>
      <div className="page-head">
        <div>
          <Link href="/admin/productos" className="small muted">← Productos</Link>
          <h1 style={{ marginTop: "0.25rem" }}>{product.name}</h1>
          <div className="row small">
            <code>{product.sku}</code>
            <span>{product.categoryName}</span>
            <span>{money(product.basePrice)}</span>
            {product.active ? <span className="badge badge-ok">Publicado</span> : <span className="badge">Inactivo</span>}
            <span>{totalAvailable} disponibles de {totalOnHand} piezas</span>
          </div>
        </div>
        {product.active && <a className="btn btn-outline" href={`/producto/${product.slug}`} target="_blank">Ver en tienda ↗</a>}
      </div>

      <div className="tabs" role="tablist">
        <button className={tab === "variants" ? "active" : ""} onClick={() => setTab("variants")}>Variantes y existencias</button>
        <button className={tab === "images" ? "active" : ""} onClick={() => setTab("images")}>Fotografías ({product.images.length})</button>
        <button className={tab === "data" ? "active" : ""} onClick={() => setTab("data")}>Datos del producto</button>
      </div>
      <ErrorBox error={actionError} />

      {tab === "variants" && (
        <div className="stack">
          <div className="table-wrap">
            <table>
              <thead><tr><th>SKU</th><th>Variante</th><th className="num">Precio</th><th className="num">Existencia</th>
                <th className="num">Reservado</th><th>Disponible</th><th>Estado</th><th></th></tr></thead>
              <tbody>
                {product.variants.map((v) => (
                  <tr key={v.id}>
                    <td><code>{v.sku}</code></td>
                    <td>{v.variantName}</td>
                    <td className="num">{money(v.effectivePrice)}</td>
                    <td className="num">{v.onHand}</td>
                    <td className="num">{v.reserved}</td>
                    <td><StockBadge available={v.available} /></td>
                    <td>{v.active ? <span className="badge badge-ok">Activa</span> : <span className="badge">Inactiva</span>}</td>
                    <td>
                      <div className="row" style={{ flexWrap: "nowrap" }}>
                        {can("INVENTORY_WRITE") && <button className="btn btn-outline btn-sm" onClick={() => setMovementFor(v)}>Movimiento</button>}
                        {canWrite && <button className="btn btn-ghost btn-sm" onClick={() => setVariantModal({ open: true, variant: v })}>Editar</button>}
                        {canWrite && <button className="btn btn-ghost btn-sm" onClick={() => removeVariant(v)} aria-label="Eliminar">✕</button>}
                      </div>
                    </td>
                  </tr>
                ))}
                {product.variants.length === 0 && <tr><td colSpan={8} className="muted">Agrega al menos una variante para registrar existencias.</td></tr>}
              </tbody>
            </table>
          </div>
          {canWrite && (
            <div><button className="btn" onClick={() => setVariantModal({ open: true })}>+ Agregar variante</button></div>
          )}
        </div>
      )}

      {tab === "images" && (
        <ImageManager productId={productId} productName={product.name} images={product.images}
          canEdit={can("MEDIA_WRITE")} onChange={reload} />
      )}

      {tab === "data" && categories && (
        <div className="stack">
          {saved && <div className="alert alert-ok">Cambios guardados.</div>}
          {canWrite ? (
            <ProductForm initial={product} categories={categories} canSetStock={false} submitLabel="Guardar cambios"
              onSubmit={async (input) => { await productApi.update(productId, input); setSaved(true); await reload(); }} />
          ) : <p className="muted">Sólo lectura.</p>}
          {canWrite && (
            <div><button className="btn btn-danger btn-sm" onClick={removeProduct}>Eliminar producto</button></div>
          )}
        </div>
      )}

      <Modal open={variantModal.open} onClose={() => setVariantModal({ open: false })}
        title={variantModal.variant ? `Editar ${variantModal.variant.sku}` : "Nueva variante"}>
        <VariantForm initial={variantModal.variant} suggestedSku={nextSku} canSetStock={can("INVENTORY_WRITE")}
          onSubmit={async (v) => {
            if (variantModal.variant) await productApi.updateVariant(productId, variantModal.variant.id, v);
            else await productApi.createVariant(productId, v);
            setVariantModal({ open: false });
            await reload();
          }} />
      </Modal>

      <Modal open={movementFor !== null} onClose={() => setMovementFor(null)} title="Movimiento de inventario">
        {movementFor && (
          <MovementForm variantId={movementFor.id}
            label={`${movementFor.sku} · ${movementFor.variantName} — existencia ${movementFor.onHand}, reservado ${movementFor.reserved}`}
            onDone={async () => { setMovementFor(null); await reload(); }} />
        )}
      </Modal>
    </>
  );
}
