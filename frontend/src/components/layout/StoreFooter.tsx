import type { Store } from "@/types";

export function StoreFooter({ store }: { store: Store | null }) {
  return (
    <footer className="site-footer">
      <div className="container footer-grid">
        <div>
          <div className="brand" style={{ color: "var(--ink)" }}>{store?.name ?? "Silver Store"}</div>
          <p className="small">Joyería y accesorios de plata. Aparta en línea y recoge en tienda.</p>
        </div>
        <div id="ubicacion">
          <strong>Ubicación y horarios</strong>
          {store?.address ? <p style={{ whiteSpace: "pre-line" }}>{store.address}</p> : <p>Próximamente.</p>}
          {store?.openingHours && <p style={{ whiteSpace: "pre-line" }}>{store.openingHours}</p>}
          {store?.mapsUrl && <a href={store.mapsUrl} target="_blank" rel="noopener noreferrer">Ver en el mapa →</a>}
        </div>
        <div>
          <strong>Contacto</strong>
          {store?.whatsappNumber && (
            <p><a href={`https://wa.me/${store.whatsappNumber}`} target="_blank" rel="noopener noreferrer">WhatsApp</a></p>
          )}
          {store?.instagramUrl && (
            <p><a href={store.instagramUrl} target="_blank" rel="noopener noreferrer">Instagram</a></p>
          )}
        </div>
      </div>
    </footer>
  );
}
