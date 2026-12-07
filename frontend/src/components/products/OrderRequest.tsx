"use client";

import Link from "next/link";
import { useState } from "react";
import { useCart } from "@/hooks/useCart";
import { api, errorMessage } from "@/lib/api";
import { money } from "@/lib/format";
import type { OrderCreated } from "@/types";

/** Lista de productos seleccionados → solicitud registrada → mensaje de WhatsApp. */
export function OrderRequest() {
  const { items, setQuantity, clear, total } = useCart();
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [notes, setNotes] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [created, setCreated] = useState<OrderCreated | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setSending(true);
    setError(null);
    try {
      const order = await api<OrderCreated>("/orders", {
        method: "POST",
        json: {
          customerName: name,
          customerPhone: phone,
          notes,
          items: items.map((i) => ({ variantId: i.variantId, quantity: i.quantity })),
        },
      });
      setCreated(order);
      clear();
      if (order.whatsappUrl) window.open(order.whatsappUrl, "_blank", "noopener");
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSending(false);
    }
  }

  if (created) {
    return (
      <div className="card stack" style={{ maxWidth: 640 }}>
        <h2>¡Solicitud registrada!</h2>
        <p>Tu número de pedido es <strong>{created.orderNumber}</strong> por {money(created.total)}.</p>
        <p className="muted">
          Envía el mensaje por WhatsApp para que confirmemos disponibilidad. Tus piezas se apartan cuando confirmamos.
        </p>
        {created.whatsappUrl ? (
          <a className="btn btn-whatsapp" href={created.whatsappUrl} target="_blank" rel="noopener noreferrer">
            Abrir WhatsApp
          </a>
        ) : (
          <pre className="card small" style={{ whiteSpace: "pre-wrap" }}>{created.message}</pre>
        )}
        <Link href="/catalogo">Seguir viendo el catálogo</Link>
      </div>
    );
  }

  if (items.length === 0) {
    return (
      <div className="stack">
        <p className="muted">Tu lista está vacía.</p>
        <Link className="btn" href="/catalogo" style={{ alignSelf: "flex-start" }}>Explorar catálogo</Link>
      </div>
    );
  }

  return (
    <div className="product-page" style={{ paddingTop: 0 }}>
      <div className="stack">
        {items.map((i) => (
          <div key={i.variantId} className="card row">
            {i.imageUrl ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img src={i.imageUrl} alt="" className="thumb" />
            ) : <div className="thumb" />}
            <div className="grow">
              <Link href={`/producto/${i.productSlug}`}><strong>{i.productName}</strong></Link>
              {i.variantName !== "Única" && <div className="small muted">{i.variantName}</div>}
              <div className="small">{money(i.unitPrice)}</div>
            </div>
            <div className="qty">
              <button type="button" onClick={() => setQuantity(i.variantId, i.quantity - 1)} aria-label="Menos">−</button>
              <span>{i.quantity}</span>
              <button type="button" onClick={() => setQuantity(i.variantId, i.quantity + 1)} aria-label="Más"
                disabled={i.quantity >= i.maxAvailable}>+</button>
            </div>
            <strong style={{ minWidth: 90, textAlign: "right" }}>{money(i.unitPrice * i.quantity)}</strong>
          </div>
        ))}
        <div className="row between">
          <button className="btn btn-ghost btn-sm" onClick={clear}>Vaciar lista</button>
          <div style={{ fontSize: "1.25rem" }}>Total: <strong>{money(total)}</strong></div>
        </div>
      </div>

      <form className="card stack" onSubmit={submit}>
        <h2>Enviar solicitud</h2>
        <p className="small muted">Registramos tu pedido y abrimos WhatsApp con el mensaje listo. Pagas al recoger.</p>
        <label>Nombre
          <input required maxLength={150} value={name} onChange={(e) => setName(e.target.value)} autoComplete="name" />
        </label>
        <label>WhatsApp / teléfono
          <input required type="tel" pattern="[+0-9 ()\-]{10,20}" value={phone}
            onChange={(e) => setPhone(e.target.value)} autoComplete="tel" placeholder="55 1234 5678" />
        </label>
        <label>Notas (opcional)
          <textarea maxLength={1000} value={notes} onChange={(e) => setNotes(e.target.value)}
            placeholder="Ej. es para regalo, horario en que pasarías…" />
        </label>
        {error && <div className="alert alert-error">{error}</div>}
        <button className="btn btn-whatsapp" disabled={sending}>
          {sending ? "Enviando…" : "Enviar por WhatsApp"}
        </button>
      </form>
    </div>
  );
}
