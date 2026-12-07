<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { catalogApi } from '@/services/catalog'
import { setPageMeta } from '@/lib/seo'
import CatalogBrowser from '@/components/store/CatalogBrowser.vue'
import NotFoundView from '@/views/NotFoundView.vue'

const route = useRoute()
const category = ref(null)
const notFound = ref(false)

watch(
  () => route.params.slug,
  async (slug) => {
    if (!slug) return
    notFound.value = false
    try {
      category.value = await catalogApi.category(slug)
      setPageMeta({
        title: category.value.name,
        description: category.value.description ?? `${category.value.name} de plata.`,
      })
    } catch {
      category.value = null
      notFound.value = true
      setPageMeta({ title: 'Categoría no encontrada', noindex: true })
    }
  },
  { immediate: true },
)
</script>

<template>
  <NotFoundView v-if="notFound" />
  <div v-else-if="category" class="container section">
    <h1>{{ category.name }}</h1>
    <p v-if="category.description" class="muted">{{ category.description }}</p>
    <CatalogBrowser :fixed-category="category.slug" />
  </div>
  <p v-else class="page-loading">Cargando…</p>
</template>
