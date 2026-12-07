<script setup>
import { onMounted, ref, watch } from 'vue'

/** Diálogo modal nativo (<dialog>). */
const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, required: true },
})
const emit = defineEmits(['close'])
const dialog = ref(null)

function sync() {
  const d = dialog.value
  if (!d) return
  if (props.open && !d.open) d.showModal()
  if (!props.open && d.open) d.close()
}

onMounted(sync)
watch(() => props.open, sync)
</script>

<template>
  <dialog ref="dialog" @close="emit('close')">
    <div class="row between" style="margin-bottom: 1rem">
      <h3 style="margin: 0">{{ title }}</h3>
      <button class="btn btn-ghost btn-sm" aria-label="Cerrar" @click="emit('close')">✕</button>
    </div>
    <slot v-if="open" />
  </dialog>
</template>
