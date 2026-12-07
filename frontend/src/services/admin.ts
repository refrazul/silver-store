import { api, qs } from "@/lib/api";
import type {
  AuditEntry, Category, Dashboard, InventoryRow, Me, Movement, MovementType, Order, OrderStatus, OrderSummary,
  Page, ProductDetail, ProductImage, ProductSummary, Role, Store, User, Variant,
} from "@/types";

export type ProductInput = {
  categoryId: number;
  sku: string;
  name: string;
  slug?: string;
  description?: string;
  material?: string;
  finish?: string;
  supplier?: string;
  weightGrams?: number | null;
  basePrice: number;
  active: boolean;
  featured: boolean;
  defaultVariant?: { initialStock: number } | null;
};

export type VariantInput = {
  sku: string;
  variantName?: string;
  size?: string;
  model?: string;
  finish?: string;
  price?: number | null;
  active: boolean;
  initialStock?: number;
};

export const authApi = {
  login: (login: string, password: string) =>
    api<{ user: Me }>("/auth/login", { method: "POST", json: { login, password } }),
  logout: () => api<void>("/auth/logout", { method: "POST" }),
  me: () => api<Me>("/auth/me"),
  changePassword: (currentPassword: string, newPassword: string) =>
    api<void>("/auth/password", { method: "PUT", json: { currentPassword, newPassword } }),
};

export const dashboardApi = { get: () => api<Dashboard>("/admin/dashboard") };

export const storeApi = {
  get: () => api<Store>("/admin/store"),
  update: (s: Omit<Store, "id" | "slug" | "currency">) => api<Store>("/admin/store", { method: "PUT", json: s }),
};

export const categoryApi = {
  list: () => api<Category[]>("/admin/categories"),
  create: (c: Partial<Category>) => api<Category>("/admin/categories", { method: "POST", json: c }),
  update: (id: number, c: Partial<Category>) => api<Category>(`/admin/categories/${id}`, { method: "PUT", json: c }),
  remove: (id: number) => api<void>(`/admin/categories/${id}`, { method: "DELETE" }),
};

export const productApi = {
  list: (p: { q?: string; categoryId?: number; active?: boolean; page?: number; size?: number }) =>
    api<Page<ProductSummary>>(`/admin/products${qs(p)}`),
  get: (id: number) => api<ProductDetail>(`/admin/products/${id}`),
  create: (p: ProductInput) => api<ProductDetail>("/admin/products", { method: "POST", json: p }),
  update: (id: number, p: ProductInput) => api<ProductDetail>(`/admin/products/${id}`, { method: "PUT", json: p }),
  remove: (id: number) => api<void>(`/admin/products/${id}`, { method: "DELETE" }),
  createVariant: (id: number, v: VariantInput) =>
    api<Variant>(`/admin/products/${id}/variants`, { method: "POST", json: v }),
  updateVariant: (id: number, variantId: number, v: VariantInput) =>
    api<Variant>(`/admin/products/${id}/variants/${variantId}`, { method: "PUT", json: v }),
  removeVariant: (id: number, variantId: number) =>
    api<void>(`/admin/products/${id}/variants/${variantId}`, { method: "DELETE" }),
  setPrimaryImage: (id: number, imageId: number) =>
    api<ProductImage>(`/admin/products/${id}/images/${imageId}/primary`, { method: "PUT" }),
  removeImage: (id: number, imageId: number) =>
    api<void>(`/admin/products/${id}/images/${imageId}`, { method: "DELETE" }),
  /** Presign → PUT al almacén (S3 o local) → registro en el producto. */
  uploadImage: async (productId: number, file: File, altText?: string) => {
    const presign = await api<{ key: string; uploadUrl: string; method: string; headers: Record<string, string> }>(
      "/admin/media/presign",
      { method: "POST", json: { productId, contentType: file.type, sizeBytes: file.size } },
    );
    const res = await fetch(presign.uploadUrl, {
      method: presign.method,
      headers: presign.headers,
      body: file,
      credentials: presign.uploadUrl.startsWith("/") ? "same-origin" : "omit",
    });
    if (!res.ok) throw new Error(`No se pudo subir la imagen (${res.status})`);
    return api<ProductImage>(`/admin/products/${productId}/images`, {
      method: "POST",
      json: { key: presign.key, altText, primary: false },
    });
  },
};

export const inventoryApi = {
  list: (p: { q?: string; lowStock?: boolean; page?: number; size?: number }) =>
    api<Page<InventoryRow>>(`/admin/inventory${qs(p)}`),
  movements: (p: { variantId?: number; page?: number; size?: number }) =>
    api<Page<Movement>>(`/admin/inventory/movements${qs(p)}`),
  register: (m: { variantId: number; type: MovementType; quantity: number; reason?: string }) =>
    api<{ onHand: number; reserved: number }>("/admin/inventory/movements", { method: "POST", json: m }),
};

export const orderApi = {
  list: (p: { status?: OrderStatus | ""; q?: string; page?: number; size?: number }) =>
    api<Page<OrderSummary>>(`/admin/orders${qs(p)}`),
  get: (id: number) => api<Order>(`/admin/orders/${id}`),
  action: (id: number, action: "confirm" | "prepare" | "ready" | "complete") =>
    api<Order>(`/admin/orders/${id}/${action}`, { method: "POST" }),
  cancel: (id: number, reason: string) =>
    api<Order>(`/admin/orders/${id}/cancel`, { method: "POST", json: { reason } }),
  notes: (id: number, internalNotes: string) =>
    api<Order>(`/admin/orders/${id}/notes`, { method: "PUT", json: { internalNotes } }),
};

export const userApi = {
  list: () => api<User[]>("/admin/users"),
  roles: () => api<Role[]>("/admin/roles"),
  create: (u: { username: string; email: string; fullName: string; password: string; roles: string[] }) =>
    api<User>("/admin/users", { method: "POST", json: u }),
  update: (id: number, u: { email: string; fullName: string; active: boolean; roles: string[] }) =>
    api<User>(`/admin/users/${id}`, { method: "PUT", json: u }),
  resetPassword: (id: number, newPassword: string) =>
    api<void>(`/admin/users/${id}/reset-password`, { method: "POST", json: { newPassword } }),
  unlock: (id: number) => api<User>(`/admin/users/${id}/unlock`, { method: "POST" }),
};

export const auditApi = {
  list: (p: { entityType?: string; entityId?: number; page?: number }) =>
    api<Page<AuditEntry>>(`/admin/audit${qs(p)}`),
};
