<script setup>
defineProps({
  available: { type: Number, required: true },
  threshold: { type: Number, default: 1 },
})
</script>

<template>
  <span v-if="available <= 0" class="badge badge-danger">Sin existencia</span>
  <span v-else-if="available <= threshold" class="badge badge-warn">{{ available }} disp.</span>
  <span v-else class="badge badge-ok">{{ available }} disp.</span>
</template>
