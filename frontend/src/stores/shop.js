import { ref } from 'vue'
import { defineStore } from 'pinia'
import { catalogApi } from '@/services/catalog'

/** Datos públicos de la tienda (nombre, WhatsApp, categorías) compartidos por encabezado y pie. */
export const useShopStore = defineStore('shop', () => {
  const store = ref(null)
  const categories = ref([])
  let loading = null

  function load() {
    loading ??= Promise.all([
      catalogApi.store().then((s) => (store.value = s)),
      catalogApi.categories().then((c) => (categories.value = c)),
    ]).catch((e) => {
      loading = null
      throw e
    })
    return loading
  }

  return { store, categories, load }
})
