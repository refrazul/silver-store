<script setup>
import { computed, ref } from 'vue'
import { errorMessage } from '@/lib/api'
import { MOVEMENT_LABELS } from '@/lib/format'
import { inventoryApi } from '@/services/admin'
import ErrorBox from '@/components/ui/ErrorBox.vue'

/** Registro de entradas, salidas y ajustes. Los ajustes exigen motivo. */
const TYPES = ['PURCHASE', 'RETURN', 'ADJUSTMENT_IN', 'ADJUSTMENT_OUT', 'SALE', 'INITIAL']

const props = defineProps({
  variantId: { type: Number, required: true },
  label: { type: String, required: true },
})
const emit = defineEmits(['done'])

const type = ref('PURCHASE')
const quantity = ref('1')
const reason = ref('')
const error = ref(null)
const busy = ref(false)
const reasonRequired = computed(() => type.value === 'ADJUSTMENT_IN' || type.value === 'ADJUSTMENT_OUT')

async function submit() {
  busy.value = true
  error.value = null
  try {
    await inventoryApi.register({
      variantId: props.variantId,
      type: type.value,
      quantity: Number(quantity.value),
      reason: reason.value || undefined,
    })
    emit('done')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <form class="stack" @submit.prevent="submit">
    <p class="muted small" style="margin: 0">{{ label }}</p>
    <label>Tipo de movimiento
      <select v-model="type">
        <option v-for="t in TYPES" :key="t" :value="t">{{ MOVEMENT_LABELS[t] }}</option>
      </select>
    </label>
    <label>Cantidad
      <input v-model="quantity" type="number" min="1" max="100000" required />
    </label>
    <label>Motivo {{ reasonRequired ? '(obligatorio)' : '(opcional)' }}
      <input v-model="reason" maxlength="250" :required="reasonRequired"
        :placeholder="reasonRequired ? 'Conteo físico, pieza dañada, extravío…' : 'Factura, proveedor…'" />
    </label>
    <ErrorBox :error="error" />
    <button class="btn" :disabled="busy">{{ busy ? 'Registrando…' : 'Registrar movimiento' }}</button>
  </form>
</template>
