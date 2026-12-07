const currency = new Intl.NumberFormat("es-MX", { style: "currency", currency: "MXN" });
const dateTime = new Intl.DateTimeFormat("es-MX", { dateStyle: "medium", timeStyle: "short" });

export const money = (n: number | undefined | null) => (n == null ? "—" : currency.format(n));

export const priceRange = (min: number, max: number) =>
  min === max ? money(min) : `${money(min)} – ${money(max)}`;

export const date = (iso?: string) => (iso ? dateTime.format(new Date(iso)) : "—");

export const STATUS_LABELS: Record<string, string> = {
  PENDING: "Pendiente",
  CONFIRMED: "Confirmado",
  PREPARING: "En preparación",
  READY: "Listo para recoger",
  COMPLETED: "Entregado",
  CANCELLED: "Cancelado",
  EXPIRED: "Expirado",
};

export const MOVEMENT_LABELS: Record<string, string> = {
  INITIAL: "Existencia inicial",
  PURCHASE: "Entrada por compra",
  RETURN: "Devolución",
  ADJUSTMENT_IN: "Ajuste (+)",
  SALE: "Venta",
  ADJUSTMENT_OUT: "Ajuste (−)",
};

export const ROLE_LABELS: Record<string, string> = {
  OWNER: "Propietario",
  MANAGER: "Gerente",
  CATALOG_ADMIN: "Catálogo",
  INVENTORY_ADMIN: "Inventario",
  ORDER_ADMIN: "Pedidos",
};
