<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { catalogApi } from '@/services/catalog'
import { useShopStore } from '@/stores/shop'
import ProductGrid from '@/components/store/ProductGrid.vue'

const { store, categories } = storeToRefs(useShopStore())
const featured = ref([])
const latest = ref([])
const loaded = ref(false)

Promise.all([
  catalogApi.products({ featured: true, size: 8 }),
  catalogApi.products({ size: 8 }),
])
  .then(([f, l]) => {
    featured.value = f.content
    latest.value = l.content
  })
  .catch(() => undefined)
  .finally(() => (loaded.value = true))

const showcase = computed(() => (featured.value.length > 0 ? featured.value : latest.value))
</script>

<template>
  <section class="hero">
    <div class="container">
      <div class="eyebrow">Plata 925 · Piezas seleccionadas</div>
      <h1>Joyería de plata para cada momento</h1>
      <p>Anillos, aretes, collares y pulseras. Elige tus piezas, envía tu solicitud por WhatsApp y recógelas en tienda.</p>
      <div class="row">
        <RouterLink class="btn" to="/catalogo">Ver catálogo</RouterLink>
        <a class="btn btn-outline" href="#ubicacion">Ubicación y horarios</a>
      </div>
    </div>
  </section>

  <section v-if="categories.length > 0" class="section">
    <div class="container">
      <h2>Categorías</h2>
      <div class="chips">
        <RouterLink v-for="c in categories" :key="c.id" class="chip" :to="`/categorias/${c.slug}`">{{ c.name }}</RouterLink>
      </div>
    </div>
  </section>

  <section class="section" style="padding-top: 0">
    <div class="container">
      <div class="row between">
        <h2>{{ featured.length > 0 ? 'Destacados' : 'Novedades' }}</h2>
        <RouterLink to="/catalogo" class="small">Ver todo →</RouterLink>
      </div>
      <p v-if="!loaded" class="page-loading">Cargando…</p>
      <ProductGrid v-else-if="showcase.length > 0" :products="showcase" />
      <p v-else class="muted">Estamos preparando el catálogo{{ store ? ` de ${store.name}` : '' }}. ¡Vuelve pronto!</p>
    </div>
  </section>

  <section class="section" style="background: #f1efeb">
    <div class="container">
      <h2>¿Cómo comprar?</h2>
      <div class="form-grid">
        <div><h3>1. Elige</h3><p class="muted">Agrega a tu lista las piezas, tallas y modelos que te gusten.</p></div>
        <div><h3>2. Envía</h3><p class="muted">Manda tu solicitud por WhatsApp con un solo clic.</p></div>
        <div><h3>3. Recoge</h3><p class="muted">Confirmamos disponibilidad, apartamos tus piezas y te avisamos cuando estén listas.</p></div>
      </div>
    </div>
  </section>
</template>
