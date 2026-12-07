<script setup>
import { priceRange } from '@/lib/format'

defineProps({ products: { type: Array, required: true } })
</script>

<template>
  <p v-if="products.length === 0" class="muted">No encontramos piezas con esos criterios.</p>
  <div v-else class="product-grid">
    <RouterLink v-for="p in products" :key="p.slug" :to="`/producto/${p.slug}`" class="product-card">
      <div class="img">
        <img v-if="p.imageUrl" :src="p.imageUrl" :alt="p.imageAlt ?? p.name" loading="lazy" />
        <div v-else class="placeholder-img" aria-hidden="true">✦</div>
        <span v-if="!p.available" class="badge sold-out">Agotado</span>
      </div>
      <span class="muted small">{{ p.categoryName }}{{ p.material ? ` · ${p.material}` : '' }}</span>
      <span class="name">{{ p.name }}</span>
      <span class="price">{{ priceRange(p.minPrice, p.maxPrice) }}</span>
    </RouterLink>
  </div>
</template>
