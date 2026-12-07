import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'

/** "Mi lista": productos seleccionados, guardados en el navegador hasta enviar la solicitud. */
const KEY = 'silverstore.cart.v1'

function load() {
  try {
    const items = JSON.parse(localStorage.getItem(KEY) ?? '[]')
    return Array.isArray(items) ? items : []
  } catch {
    return []
  }
}

export const useCartStore = defineStore('cart', () => {
  const items = ref(load())

  watch(items, (value) => localStorage.setItem(KEY, JSON.stringify(value)), { deep: true })

  // Sincroniza entre pestañas.
  window.addEventListener('storage', (e) => {
    if (e.key === KEY) items.value = load()
  })

  const count = computed(() => items.value.reduce((s, i) => s + i.quantity, 0))
  const total = computed(() => items.value.reduce((s, i) => s + i.quantity * i.unitPrice, 0))

  /** item: { variantId, productSlug, productName, variantName, imageUrl, unitPrice, quantity, maxAvailable } */
  function add(item) {
    const existing = items.value.find((i) => i.variantId === item.variantId)
    if (existing) {
      existing.quantity = Math.min(existing.quantity + item.quantity, item.maxAvailable)
      existing.maxAvailable = item.maxAvailable
      existing.unitPrice = item.unitPrice
    } else {
      items.value.push({ ...item, quantity: Math.min(item.quantity, item.maxAvailable) })
    }
  }

  function setQuantity(variantId, quantity) {
    items.value = items.value
      .map((i) => (i.variantId === variantId ? { ...i, quantity: Math.max(0, Math.min(quantity, i.maxAvailable)) } : i))
      .filter((i) => i.quantity > 0)
  }

  function clear() {
    items.value = []
  }

  return { items, count, total, add, setQuantity, clear }
})
