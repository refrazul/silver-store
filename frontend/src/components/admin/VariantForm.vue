<script setup>
import { reactive, ref } from 'vue'
import { errorMessage } from '@/lib/api'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const props = defineProps({
  initial: { type: Object, default: null },
  suggestedSku: { type: String, default: '' },
  canSetStock: { type: Boolean, default: false },
  /** async (variantInput) => void */
  onSave: { type: Function, required: true },
})

const i = props.initial
const f = reactive({
  sku: i?.sku ?? props.suggestedSku,
  variantName: i?.variantName ?? '',
  size: i?.size ?? '',
  model: i?.model ?? '',
  finish: i?.finish ?? '',
  price: i?.price?.toString() ?? '',
  active: i?.active ?? true,
  initialStock: '0',
})
const error = ref(null)
const busy = ref(false)

async function submit() {
  busy.value = true
  error.value = null
  try {
    await props.onSave({
      sku: f.sku,
      variantName: f.variantName,
      size: f.size,
      model: f.model,
      finish: f.finish,
      price: f.price === '' ? null : Number(f.price),
      active: f.active,
      initialStock: !i && props.canSetStock ? Number(f.initialStock || 0) : undefined,
    })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <form class="stack" @submit.prevent="submit">
    <div class="form-grid">
      <label>SKU<input v-model="f.sku" required maxlength="100" pattern="[A-Za-z0-9._\-]+" /></label>
      <label>Talla / longitud<input v-model="f.size" maxlength="50" placeholder="7, 45 cm…" /></label>
      <label>Modelo<input v-model="f.model" maxlength="80" /></label>
      <label>Acabado<input v-model="f.finish" maxlength="80" /></label>
      <label>Nombre visible
        <input v-model="f.variantName" maxlength="120" placeholder="Automático" />
        <span class="hint">Si lo dejas vacío: “Talla 7 · Corazón · Brillante”.</span>
      </label>
      <label>Precio propio (MXN)
        <input v-model="f.price" type="number" min="0" step="0.01" placeholder="Precio base" />
      </label>
      <label v-if="!initial && canSetStock">Existencia inicial
        <input v-model="f.initialStock" type="number" min="0" max="100000" />
      </label>
    </div>
    <label class="inline"><input v-model="f.active" type="checkbox" /> Activa</label>
    <p v-if="initial" class="hint">La existencia se modifica desde “Movimiento”, nunca editando la cantidad.</p>
    <ErrorBox :error="error" />
    <button class="btn" :disabled="busy">{{ busy ? 'Guardando…' : initial ? 'Guardar variante' : 'Agregar variante' }}</button>
  </form>
</template>
