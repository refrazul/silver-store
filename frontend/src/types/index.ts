export type Page<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type Store = {
  id: number;
  name: string;
  slug: string;
  whatsappNumber?: string;
  currency: string;
  address?: string;
  openingHours?: string;
  mapsUrl?: string;
  instagramUrl?: string;
  lowStockThreshold: number;
};

export type Category = {
  id: number;
  parentId?: number;
  name: string;
  slug: string;
  description?: string;
  imageUrl?: string;
  active: boolean;
};

// ---------- Catálogo público ----------

export type ProductCard = {
  slug: string;
  name: string;
  categoryName: string;
  categorySlug: string;
  material?: string;
  minPrice: number;
  maxPrice: number;
  imageUrl?: string;
  imageAlt?: string;
  available: boolean;
  featured: boolean;
};

export type PublicVariant = {
  id: number;
  name: string;
  size?: string;
  model?: string;
  finish?: string;
  price: number;
  available: number;
};

export type PublicProduct = {
  slug: string;
  sku: string;
  name: string;
  description?: string;
  material?: string;
  finish?: string;
  weightGrams?: number;
  categoryName: string;
  categorySlug: string;
  minPrice: number;
  maxPrice: number;
  images: { url: string; altText?: string }[];
  variants: PublicVariant[];
};

export type CartItem = {
  variantId: number;
  productSlug: string;
  productName: string;
  variantName: string;
  unitPrice: number;
  imageUrl?: string;
  quantity: number;
  maxAvailable: number;
};

export type OrderCreated = {
  orderNumber: string;
  total: number;
  whatsappUrl?: string;
  message: string;
};

// ---------- Panel ----------

export type Me = {
  id: number;
  username: string;
  email: string;
  fullName: string;
  roles: string[];
  permissions: string[];
  storeId: number;
};

export type Variant = {
  id: number;
  sku: string;
  variantName: string;
  size?: string;
  model?: string;
  finish?: string;
  price?: number;
  effectivePrice: number;
  active: boolean;
  onHand: number;
  reserved: number;
  available: number;
};

export type ProductImage = { id: number; url: string; altText?: string; position: number; primary: boolean };

export type ProductSummary = {
  id: number;
  sku: string;
  name: string;
  slug: string;
  categoryId: number;
  categoryName: string;
  basePrice: number;
  active: boolean;
  featured: boolean;
  variantCount: number;
  onHand: number;
  available: number;
  imageUrl?: string;
};

export type ProductDetail = {
  id: number;
  sku: string;
  name: string;
  slug: string;
  description?: string;
  material?: string;
  finish?: string;
  supplier?: string;
  weightGrams?: number;
  basePrice: number;
  active: boolean;
  featured: boolean;
  categoryId: number;
  categoryName: string;
  createdAt: string;
  updatedAt: string;
  variants: Variant[];
  images: ProductImage[];
};

export type InventoryRow = {
  variantId: number;
  productId: number;
  sku: string;
  productName: string;
  variantName: string;
  variantActive: boolean;
  productActive: boolean;
  onHand: number;
  reserved: number;
};

export type MovementType = "INITIAL" | "PURCHASE" | "RETURN" | "ADJUSTMENT_IN" | "SALE" | "ADJUSTMENT_OUT";

export type Movement = {
  id: number;
  variantId: number;
  sku: string;
  productName: string;
  variantName: string;
  type: MovementType;
  quantity: number;
  balanceAfter: number;
  reason?: string;
  referenceType?: string;
  referenceId?: number;
  userName?: string;
  createdAt: string;
};

export type OrderStatus = "PENDING" | "CONFIRMED" | "PREPARING" | "READY" | "COMPLETED" | "CANCELLED" | "EXPIRED";

export type OrderSummary = {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  pickupStatus: string;
  customerName?: string;
  customerPhone?: string;
  total: number;
  createdAt: string;
};

export type OrderItem = {
  id: number;
  variantId?: number;
  productName: string;
  variantDescription?: string;
  sku?: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
};

export type Order = OrderSummary & {
  customerNotes?: string;
  internalNotes?: string;
  cancellationReason?: string;
  subtotal: number;
  updatedAt: string;
  confirmedAt?: string;
  completedAt?: string;
  items: OrderItem[];
  availableActions: string[];
  customerWhatsappUrl?: string;
};

export type User = {
  id: number;
  username: string;
  email: string;
  fullName: string;
  active: boolean;
  locked: boolean;
  lastLoginAt?: string;
  createdAt: string;
  roles: string[];
};

export type Role = { id: number; name: string; description?: string; permissions: string[] };

export type Dashboard = {
  activeProducts: number;
  activeVariants: number;
  totalUnits: number;
  lowStockVariants: number;
  pendingOrders: number;
  confirmedOrders: number;
  readyOrders: number;
};

export type AuditEntry = {
  id: number;
  userId?: number;
  action: string;
  entityType: string;
  entityId?: number;
  details?: Record<string, unknown>;
  createdAt: string;
};
