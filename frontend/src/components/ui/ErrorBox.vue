<script setup>
defineProps({ error: { type: String, default: null } })
</script>

<template>
  <div v-if="error" class="alert alert-error" role="alert">{{ error }}</div>
</template>
