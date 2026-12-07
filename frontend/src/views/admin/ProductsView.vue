<script setup>
import { reactive, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { categoryApi, productApi } from '@/services/admin'
import { money } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import PaginationBar from '@/components/ui/PaginationBar.vue'
import StockBadge from '@/components/ui/StockBadge.vue'

const auth = useAuthStore()
const q = ref('')
const filters = reactive({ search: '', categoryId: '', active: '', page: 0 })

const { data: categories } = useAsync(() => categoryApi.list())
const { data, error, loading } = useAsync(
  () =>
    productApi.list({
      q: filters.search,
      categoryId: filters.categoryId || undefined,
      active: filters.active === '' ? undefined : filters.active,
      page: filters.page,
      size: 25,
    }),
  () => ({ ...filters }),
)

function search() {
  filters.page = 0
  filters.search = q.value
}
</script>

<template>
  <div class="page-head">
    <h1>Productos</h1>
    <div class="row">
      <a class="btn btn-outline" href="/api/v1/admin/products/export.csv">Exportar CSV</a>
      <RouterLink v-if="auth.can('PRODUCT_WRITE')" class="btn" to="/admin/productos/nuevo">+ Nuevo producto</RouterLink>
    </div>
  </div>
  <form class="row" style="margin-bottom: 1rem" @submit.prevent="search">
    <input v-model="q" class="grow" style="max-width: 320px" placeholder="Buscar por nombre o SKU" />
    <select v-model="filters.categoryId" style="width: 200px" @change="filters.page = 0">
      <option value="">Todas las categorías</option>
      <option v-for="c in categories ?? []" :key="c.id" :value="c.id">{{ c.name }}</option>
    </select>
    <select v-model="filters.active" style="width: 160px" @change="filters.page = 0">
      <option value="">Todos</option>
      <option value="true">Publicados</option>
      <option value="false">Inactivos</option>
    </select>
    <button class="btn btn-outline">Buscar</button>
  </form>
  <ErrorBox :error="error" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <template v-if="data">
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th></th><th>SKU</th><th>Producto</th><th>Categoría</th><th class="num">Precio</th>
            <th class="num">Variantes</th><th class="num">Existencia</th><th>Disponible</th><th>Estado</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in data.content" :key="p.id">
            <td>
              <img v-if="p.imageUrl" class="thumb" :src="p.imageUrl" alt="" />
              <div v-else class="thumb" />
            </td>
            <td><code>{{ p.sku }}</code></td>
            <td><RouterLink :to="`/admin/productos/${p.id}`"><strong>{{ p.name }}</strong></RouterLink></td>
            <td>{{ p.categoryName }}</td>
            <td class="num">{{ money(p.basePrice) }}</td>
            <td class="num">{{ p.variantCount }}</td>
            <td class="num">{{ p.onHand }}</td>
            <td><StockBadge :available="p.available" /></td>
            <td>
              <span v-if="p.active" class="badge badge-ok">Publicado</span>
              <span v-else class="badge">Inactivo</span>
              <span v-if="p.featured" class="badge badge-info" style="margin-left: 4px">Destacado</span>
            </td>
          </tr>
          <tr v-if="data.content.length === 0">
            <td colspan="9" class="muted">Sin productos. Crea el primero con “Nuevo producto”.</td>
          </tr>
        </tbody>
      </table>
    </div>
    <PaginationBar :page="data" @change="filters.page = $event" />
  </template>
</template>
