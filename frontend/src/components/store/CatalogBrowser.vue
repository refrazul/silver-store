<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { catalogApi } from '@/services/catalog'
import { useShopStore } from '@/stores/shop'
import { errorMessage } from '@/lib/api'
import ProductGrid from './ProductGrid.vue'
import ErrorBox from '@/components/ui/ErrorBox.vue'

/** Búsqueda y filtros del catálogo; el estado vive en la URL (?q&category&material&sort&page). */
const props = defineProps({ fixedCategory: { type: String, default: null } })

const route = useRoute()
const router = useRouter()
const { categories } = storeToRefs(useShopStore())

const materials = ref([])
const result = ref(null)
const loading = ref(false)
const error = ref(null)

const first = (v) => (Array.isArray(v) ? v[0] : v) ?? ''
const params = computed(() => ({
  q: first(route.query.q),
  category: first(route.query.category),
  material: first(route.query.material),
  sort: first(route.query.sort),
  page: Math.max(0, Number(first(route.query.page)) || 0),
}))

const form = reactive({ q: '', category: '', material: '', sort: '' })

catalogApi.materials().then((m) => (materials.value = m)).catch(() => undefined)

let requestId = 0
async function load() {
  const id = ++requestId
  const p = params.value
  Object.assign(form, { q: p.q, category: p.category, material: p.material, sort: p.sort })
  loading.value = true
  error.value = null
  try {
    const data = await catalogApi.products({
      q: p.q,
      category: props.fixedCategory ?? p.category,
      material: p.material,
      sort: p.sort,
      page: p.page,
      size: 24,
    })
    if (id === requestId) result.value = data
  } catch (e) {
    if (id === requestId) error.value = errorMessage(e)
  } finally {
    if (id === requestId) loading.value = false
  }
}

watch([params, () => props.fixedCategory], load, { immediate: true })

function clean(query) {
  return Object.fromEntries(Object.entries(query).filter(([, v]) => v !== '' && v !== null && v !== undefined && v !== 0))
}

function apply() {
  router.push({ query: clean({ ...form, category: props.fixedCategory ? '' : form.category }) })
}

function goToPage(page) {
  router.push({ query: clean({ ...route.query, page }) })
}
</script>

<template>
  <div class="catalog-layout">
    <aside class="filters stack">
      <form class="stack" role="search" @submit.prevent="apply">
        <label>
          Buscar
          <input v-model="form.q" type="search" placeholder="Anillo, cadena, SKU…" />
        </label>
        <label v-if="!fixedCategory">
          Categoría
          <select v-model="form.category">
            <option value="">Todas</option>
            <option v-for="c in categories" :key="c.id" :value="c.slug">{{ c.name }}</option>
          </select>
        </label>
        <label v-if="materials.length > 0">
          Material
          <select v-model="form.material">
            <option value="">Todos</option>
            <option v-for="m in materials" :key="m" :value="m">{{ m }}</option>
          </select>
        </label>
        <label>
          Ordenar
          <select v-model="form.sort">
            <option value="">Destacados</option>
            <option value="price_asc">Precio: menor a mayor</option>
            <option value="price_desc">Precio: mayor a menor</option>
            <option value="name">Nombre</option>
          </select>
        </label>
        <button class="btn" type="submit">Aplicar</button>
        <RouterLink :to="{ query: {} }" class="small muted">Limpiar filtros</RouterLink>
      </form>
    </aside>
    <section>
      <ErrorBox :error="error" />
      <p v-if="loading && !result" class="page-loading">Cargando…</p>
      <template v-if="result">
        <p class="muted small">{{ result.totalElements }} pieza(s)</p>
        <ProductGrid :products="result.content" />
        <nav v-if="result.totalPages > 1" class="pagination" aria-label="Paginación">
          <button v-if="params.page > 0" class="btn btn-outline btn-sm" @click="goToPage(params.page - 1)">← Anterior</button>
          <span class="small muted">Página {{ params.page + 1 }} de {{ result.totalPages }}</span>
          <button v-if="params.page + 1 < result.totalPages" class="btn btn-outline btn-sm" @click="goToPage(params.page + 1)">Siguiente →</button>
        </nav>
      </template>
    </section>
  </div>
</template>
