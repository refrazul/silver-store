<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { catalogApi } from '@/services/catalog'
import { useCartStore } from '@/stores/cart'
import { money } from '@/lib/format'
import { setJsonLd, setPageMeta } from '@/lib/seo'
import NotFoundView from '@/views/NotFoundView.vue'

const route = useRoute()
const cart = useCartStore()

const product = ref(null)
const notFound = ref(false)
const variantId = ref(null)
const quantity = ref(1)
const image = ref(0)
const added = ref(false)

const variant = computed(() => product.value?.variants.find((v) => v.id === variantId.value))
const single = computed(() => product.value?.variants.length === 1)
const available = computed(() => variant.value?.available ?? 0)

function publishSeo(p) {
  const description = p.description?.slice(0, 160) ?? `${p.name} — ${p.material ?? 'plata'}.`
  setPageMeta({ title: p.name, description, image: p.images[0]?.url })
  setJsonLd({
    '@context': 'https://schema.org',
    '@type': 'Product',
    name: p.name,
    sku: p.sku,
    description: p.description,
    material: p.material,
    image: p.images.map((i) => new URL(i.url, location.origin).href),
    offers: {
      '@type': 'AggregateOffer',
      priceCurrency: 'MXN',
      lowPrice: p.minPrice,
      highPrice: p.maxPrice,
      availability: p.variants.some((v) => v.available > 0) ? 'https://schema.org/InStock' : 'https://schema.org/OutOfStock',
    },
  })
}

watch(
  () => route.params.slug,
  async (slug) => {
    if (!slug) return
    notFound.value = false
    try {
      const p = await catalogApi.product(slug)
      product.value = p
      variantId.value = (p.variants.find((v) => v.available > 0) ?? p.variants[0])?.id ?? null
      quantity.value = 1
      image.value = 0
      added.value = false
      publishSeo(p)
    } catch {
      product.value = null
      notFound.value = true
      setPageMeta({ title: 'Producto no encontrado', noindex: true })
      setJsonLd(null)
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => setJsonLd(null))

function selectVariant(id) {
  variantId.value = id
  quantity.value = 1
  added.value = false
}

function addToList() {
  const v = variant.value
  if (!v || available.value < 1) return
  cart.add({
    variantId: v.id,
    productSlug: product.value.slug,
    productName: product.value.name,
    variantName: v.name,
    unitPrice: v.price,
    imageUrl: product.value.images[0]?.url,
    quantity: quantity.value,
    maxAvailable: available.value,
  })
  added.value = true
}
</script>

<template>
  <NotFoundView v-if="notFound" />
  <p v-else-if="!product" class="page-loading">Cargando…</p>
  <div v-else class="container">
    <nav class="breadcrumbs" aria-label="Ruta">
      <RouterLink to="/">Inicio</RouterLink> /
      <RouterLink :to="`/categorias/${product.categorySlug}`">{{ product.categoryName }}</RouterLink> /
      {{ product.name }}
    </nav>

    <div class="product-page">
      <div>
        <div class="gallery-main">
          <img v-if="product.images.length > 0" :src="product.images[image].url" :alt="product.images[image].altText ?? product.name" />
          <div v-else class="placeholder-img" aria-hidden="true">✦</div>
        </div>
        <div v-if="product.images.length > 1" class="gallery-thumbs">
          <button v-for="(img, i) in product.images" :key="img.url" :class="{ active: i === image }" :aria-label="`Ver imagen ${i + 1}`" @click="image = i">
            <img :src="img.url" alt="" />
          </button>
        </div>
      </div>

      <div class="stack">
        <div>
          <div class="eyebrow">{{ product.categoryName }}</div>
          <h1>{{ product.name }}</h1>
          <div style="font-size: 1.5rem">{{ money(variant?.price ?? product.minPrice) }}</div>
        </div>

        <div v-if="!single" class="stack" style="gap: 0.5rem">
          <strong class="small">Elige una opción</strong>
          <div class="variant-options" role="radiogroup">
            <button v-for="v in product.variants" :key="v.id" type="button" role="radio" :aria-checked="v.id === variantId"
              class="variant-option" :class="{ selected: v.id === variantId }" :disabled="v.available < 1" @click="selectVariant(v.id)">
              {{ v.name }}
            </button>
          </div>
        </div>

        <template v-if="available > 0">
          <p class="small muted" style="margin: 0">{{ available <= 2 ? `¡Últimas ${available} pieza(s)!` : 'Disponible' }}</p>
          <div class="row">
            <div class="qty" aria-label="Cantidad">
              <button type="button" aria-label="Menos" @click="quantity = Math.max(1, quantity - 1)">−</button>
              <span>{{ quantity }}</span>
              <button type="button" aria-label="Más" @click="quantity = Math.min(available, quantity + 1)">+</button>
            </div>
            <button class="btn grow" @click="addToList">Agregar a mi lista</button>
          </div>
          <div v-if="added" class="alert alert-ok">
            Agregado. <RouterLink to="/lista"><strong>Ver mi lista y enviar por WhatsApp →</strong></RouterLink>
          </div>
        </template>
        <div v-else class="alert alert-info">Agotado por el momento. Escríbenos por WhatsApp para saber cuándo vuelve.</div>

        <p v-if="product.description" style="white-space: pre-line">{{ product.description }}</p>

        <dl class="specs">
          <template v-if="product.material"><dt>Material</dt><dd>{{ product.material }}</dd></template>
          <template v-if="product.finish"><dt>Acabado</dt><dd>{{ product.finish }}</dd></template>
          <template v-if="product.weightGrams"><dt>Peso</dt><dd>{{ product.weightGrams }} g</dd></template>
          <template v-if="variant?.size"><dt>Talla</dt><dd>{{ variant.size }}</dd></template>
          <template v-if="variant?.model"><dt>Modelo</dt><dd>{{ variant.model }}</dd></template>
          <dt>Código</dt><dd>{{ product.sku }}</dd>
        </dl>
      </div>
    </div>
  </div>
</template>
