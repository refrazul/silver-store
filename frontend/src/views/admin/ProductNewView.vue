<script setup>
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { categoryApi, productApi } from '@/services/admin'
import ProductForm from '@/components/admin/ProductForm.vue'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const router = useRouter()
const auth = useAuthStore()
const { data: categories, error, loading } = useAsync(() => categoryApi.list())

async function create(input) {
  const p = await productApi.create(input)
  router.push(`/admin/productos/${p.id}`)
}
</script>

<template>
  <div class="page-head">
    <h1>Nuevo producto</h1>
    <RouterLink to="/admin/productos">← Productos</RouterLink>
  </div>
  <ErrorBox :error="error" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <ProductForm v-if="categories" :categories="categories" :can-set-stock="auth.can('INVENTORY_WRITE')" submit-label="Crear producto" :on-save="create" />
</template>
