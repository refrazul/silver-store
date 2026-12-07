import { api, qs } from '@/lib/api'

/** API pública de la tienda (sin sesión). */
export const catalogApi = {
  store: () => api('/store'),
  categories: () => api('/categories'),
  category: (slug) => api(`/categories/${encodeURIComponent(slug)}`),
  products: (p) => api(`/products${qs(p)}`),
  materials: () => api('/products/materials'),
  product: (slug) => api(`/products/${encodeURIComponent(slug)}`),
  createOrder: (order) => api('/orders', { method: 'POST', json: order }),
}
