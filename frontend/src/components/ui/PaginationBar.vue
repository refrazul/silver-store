<script setup>
defineProps({ page: { type: Object, default: null } })
defineEmits(['change'])
</script>

<template>
  <div v-if="page && page.totalPages > 1" class="pagination">
    <button class="btn btn-outline btn-sm" :disabled="page.page === 0" aria-label="Página anterior" @click="$emit('change', page.page - 1)">←</button>
    <span class="small muted">Página {{ page.page + 1 }} de {{ page.totalPages }}</span>
    <button class="btn btn-outline btn-sm" :disabled="page.page + 1 >= page.totalPages" aria-label="Página siguiente" @click="$emit('change', page.page + 1)">→</button>
  </div>
</template>
