<script setup>
import { computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useShopStore } from '@/stores/shop'
import { useCartStore } from '@/stores/cart'

const shop = useShopStore()
const { store, categories } = storeToRefs(shop)
const cart = useCartStore()

const topCategories = computed(() => categories.value.filter((c) => !c.parentId).slice(0, 5))

onMounted(() => shop.load().catch(() => undefined))
</script>

<template>
  <header class="site-header">
    <div class="container">
      <RouterLink to="/" class="brand">{{ store?.name ?? 'Silver Store' }}</RouterLink>
      <nav class="nav" aria-label="Categorías">
        <RouterLink to="/catalogo">Catálogo</RouterLink>
        <RouterLink v-for="c in topCategories" :key="c.id" :to="`/categorias/${c.slug}`">{{ c.name }}</RouterLink>
      </nav>
      <RouterLink to="/lista" class="cart-link" :aria-label="`Mi lista, ${cart.count} piezas`">
        Mi lista
        <span v-if="cart.count > 0" class="cart-count">{{ cart.count }}</span>
      </RouterLink>
    </div>
  </header>

  <main>
    <RouterView />
  </main>

  <footer class="site-footer">
    <div class="container footer-grid">
      <div>
        <div class="brand" style="color: var(--ink)">{{ store?.name ?? 'Silver Store' }}</div>
        <p class="small">Joyería y accesorios de plata. Aparta en línea y recoge en tienda.</p>
      </div>
      <div id="ubicacion">
        <strong>Ubicación y horarios</strong>
        <p v-if="store?.address" style="white-space: pre-line">{{ store.address }}</p>
        <p v-else>Próximamente.</p>
        <p v-if="store?.openingHours" style="white-space: pre-line">{{ store.openingHours }}</p>
        <a v-if="store?.mapsUrl" :href="store.mapsUrl" target="_blank" rel="noopener noreferrer">Ver en el mapa →</a>
      </div>
      <div>
        <strong>Contacto</strong>
        <p v-if="store?.whatsappNumber">
          <a :href="`https://wa.me/${store.whatsappNumber}`" target="_blank" rel="noopener noreferrer">WhatsApp</a>
        </p>
        <p v-if="store?.instagramUrl">
          <a :href="store.instagramUrl" target="_blank" rel="noopener noreferrer">Instagram</a>
        </p>
      </div>
    </div>
  </footer>
</template>
