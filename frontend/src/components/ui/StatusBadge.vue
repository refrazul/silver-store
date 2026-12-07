<script setup>
import { computed } from 'vue'
import { STATUS_LABELS } from '@/lib/format'

const props = defineProps({ status: { type: String, required: true } })

const TONES = {
  PENDING: 'badge-warn',
  CONFIRMED: 'badge-info',
  PREPARING: 'badge-info',
  READY: 'badge-ok',
  COMPLETED: 'badge-ok',
  CANCELLED: 'badge-danger',
  EXPIRED: '',
}
const tone = computed(() => TONES[props.status] ?? '')
</script>

<template>
  <span class="badge" :class="tone">{{ STATUS_LABELS[status] ?? status }}</span>
</template>
