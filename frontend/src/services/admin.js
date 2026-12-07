import { api, qs } from '@/lib/api'

export const authApi = {
  login: (login, password) => api('/auth/login', { method: 'POST', json: { login, password } }),
  logout: () => api('/auth/logout', { method: 'POST' }),
  me: () => api('/auth/me'),
  changePassword: (currentPassword, newPassword) =>
    api('/auth/password', { method: 'PUT', json: { currentPassword, newPassword } }),
}

export const dashboardApi = { get: () => api('/admin/dashboard') }

export const storeApi = {
  get: () => api('/admin/store'),
  update: (s) => api('/admin/store', { method: 'PUT', json: s }),
}

export const categoryApi = {
  list: () => api('/admin/categories'),
  create: (c) => api('/admin/categories', { method: 'POST', json: c }),
  update: (id, c) => api(`/admin/categories/${id}`, { method: 'PUT', json: c }),
  remove: (id) => api(`/admin/categories/${id}`, { method: 'DELETE' }),
}

export const productApi = {
  list: (p) => api(`/admin/products${qs(p)}`),
  get: (id) => api(`/admin/products/${id}`),
  create: (p) => api('/admin/products', { method: 'POST', json: p }),
  update: (id, p) => api(`/admin/products/${id}`, { method: 'PUT', json: p }),
  remove: (id) => api(`/admin/products/${id}`, { method: 'DELETE' }),
  createVariant: (id, v) => api(`/admin/products/${id}/variants`, { method: 'POST', json: v }),
  updateVariant: (id, variantId, v) => api(`/admin/products/${id}/variants/${variantId}`, { method: 'PUT', json: v }),
  removeVariant: (id, variantId) => api(`/admin/products/${id}/variants/${variantId}`, { method: 'DELETE' }),
  setPrimaryImage: (id, imageId) => api(`/admin/products/${id}/images/${imageId}/primary`, { method: 'PUT' }),
  removeImage: (id, imageId) => api(`/admin/products/${id}/images/${imageId}`, { method: 'DELETE' }),
  /** Presign → PUT al almacén (S3 o local) → registro en el producto. */
  async uploadImage(productId, file, altText) {
    const presign = await api('/admin/media/presign', {
      method: 'POST',
      json: { productId, contentType: file.type, sizeBytes: file.size },
    })
    const res = await fetch(presign.uploadUrl, {
      method: presign.method,
      headers: presign.headers,
      body: file,
      credentials: presign.uploadUrl.startsWith('/') ? 'same-origin' : 'omit',
    })
    if (!res.ok) throw new Error(`No se pudo subir la imagen (${res.status})`)
    return api(`/admin/products/${productId}/images`, {
      method: 'POST',
      json: { key: presign.key, altText, primary: false },
    })
  },
}

export const inventoryApi = {
  list: (p) => api(`/admin/inventory${qs(p)}`),
  movements: (p) => api(`/admin/inventory/movements${qs(p)}`),
  register: (m) => api('/admin/inventory/movements', { method: 'POST', json: m }),
}

export const orderApi = {
  list: (p) => api(`/admin/orders${qs(p)}`),
  get: (id) => api(`/admin/orders/${id}`),
  action: (id, action) => api(`/admin/orders/${id}/${action}`, { method: 'POST' }),
  cancel: (id, reason) => api(`/admin/orders/${id}/cancel`, { method: 'POST', json: { reason } }),
  notes: (id, internalNotes) => api(`/admin/orders/${id}/notes`, { method: 'PUT', json: { internalNotes } }),
}

export const userApi = {
  list: () => api('/admin/users'),
  roles: () => api('/admin/roles'),
  create: (u) => api('/admin/users', { method: 'POST', json: u }),
  update: (id, u) => api(`/admin/users/${id}`, { method: 'PUT', json: u }),
  resetPassword: (id, newPassword) => api(`/admin/users/${id}/reset-password`, { method: 'POST', json: { newPassword } }),
  unlock: (id) => api(`/admin/users/${id}/unlock`, { method: 'POST' }),
}

export const auditApi = {
  list: (p) => api(`/admin/audit${qs(p)}`),
}
