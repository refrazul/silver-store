import { ref, watch } from 'vue'
import { errorMessage } from '@/lib/api'

/**
 * Carga asíncrona con estado. `source` (opcional) es un getter reactivo: cuando cambia se vuelve a cargar.
 * Se descartan respuestas de peticiones anteriores.
 */
export function useAsync(loader, source) {
  const data = ref(null)
  const error = ref(null)
  const loading = ref(false)
  let requestId = 0

  async function reload() {
    const id = ++requestId
    loading.value = true
    error.value = null
    try {
      const result = await loader()
      if (id === requestId) data.value = result
    } catch (e) {
      if (id === requestId) error.value = errorMessage(e)
    } finally {
      if (id === requestId) loading.value = false
    }
  }

  if (source) watch(source, reload, { immediate: true, deep: true })
  else reload()

  return { data, error, loading, reload }
}
