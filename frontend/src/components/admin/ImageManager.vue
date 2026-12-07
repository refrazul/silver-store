<script setup>
import { ref } from 'vue'
import { errorMessage } from '@/lib/api'
import { productApi } from '@/services/admin'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const MAX_BYTES = 5 * 1024 * 1024
const TYPES = ['image/jpeg', 'image/png', 'image/webp']

const props = defineProps({
  productId: { type: Number, required: true },
  productName: { type: String, required: true },
  images: { type: Array, required: true },
  canEdit: { type: Boolean, default: false },
})
const emit = defineEmits(['change'])

const busy = ref(false)
const error = ref(null)

async function upload(event) {
  const input = event.target
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (files.length === 0) return
  busy.value = true
  error.value = null
  try {
    for (const file of files) {
      if (!TYPES.includes(file.type)) throw new Error(`${file.name}: usa JPG, PNG o WebP`)
      if (file.size > MAX_BYTES) throw new Error(`${file.name}: máximo 5 MB`)
      await productApi.uploadImage(props.productId, file, props.productName)
    }
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
    emit('change')
  }
}

async function act(fn) {
  error.value = null
  try {
    await fn()
    emit('change')
  } catch (e) {
    error.value = errorMessage(e)
  }
}

function remove(img) {
  if (confirm('¿Eliminar esta imagen?')) act(() => productApi.removeImage(props.productId, img.id))
}
</script>

<template>
  <div class="stack">
    <label v-if="canEdit" class="card" style="cursor: pointer; border-style: dashed; box-shadow: none">
      {{ busy ? 'Subiendo…' : 'Agregar fotografías (JPG, PNG o WebP, máx. 5 MB)' }}
      <input type="file" :accept="TYPES.join(',')" multiple :disabled="busy" class="sr-only" @change="upload" />
      <span class="hint">Estándar: fondo neutro, imagen principal + detalle + referencia de escala.</span>
    </label>
    <ErrorBox :error="error" />
    <div class="image-grid">
      <div v-for="img in images" :key="img.id" class="image-tile">
        <img :src="img.url" :alt="img.altText ?? ''" />
        <div class="row">
          <span v-if="img.primary" class="badge badge-ok">Principal</span>
          <button v-else-if="canEdit" class="btn btn-ghost btn-sm" @click="act(() => productApi.setPrimaryImage(productId, img.id))">Hacer principal</button>
          <button v-if="canEdit" class="btn btn-ghost btn-sm" aria-label="Eliminar imagen" @click="remove(img)">✕</button>
        </div>
      </div>
      <p v-if="images.length === 0" class="muted small">Sin fotografías.</p>
    </div>
  </div>
</template>
