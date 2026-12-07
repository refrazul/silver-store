<script setup>
import { computed } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { dashboardApi } from '@/services/admin'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const auth = useAuthStore()
const { data, error, loading } = useAsync(() => dashboardApi.get())
const firstName = computed(() => auth.me?.fullName.split(' ')[0] ?? '')
</script>

<template>
  <div class="page-head">
    <h1>Hola, {{ firstName }}</h1>
    <RouterLink v-if="auth.can('PRODUCT_WRITE')" class="btn" to="/admin/productos/nuevo">+ Nuevo producto</RouterLink>
  </div>
  <ErrorBox :error="error" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <div v-if="data" class="stack">
    <div class="stat-grid">
      <RouterLink :to="{ path: '/admin/pedidos', query: { status: 'PENDING' } }" class="stat">
        <div class="value">{{ data.pendingOrders }}</div><div class="label">Solicitudes por confirmar</div>
      </RouterLink>
      <RouterLink :to="{ path: '/admin/pedidos', query: { status: 'CONFIRMED' } }" class="stat">
        <div class="value">{{ data.confirmedOrders }}</div><div class="label">Pedidos apartados</div>
      </RouterLink>
      <RouterLink :to="{ path: '/admin/pedidos', query: { status: 'READY' } }" class="stat">
        <div class="value">{{ data.readyOrders }}</div><div class="label">Listos para recoger</div>
      </RouterLink>
    </div>
    <div class="stat-grid">
      <div class="stat"><div class="value">{{ data.activeProducts }}</div><div class="label">Productos activos</div></div>
      <div class="stat"><div class="value">{{ data.activeVariants }}</div><div class="label">Variantes activas</div></div>
      <div class="stat"><div class="value">{{ data.totalUnits }}</div><div class="label">Piezas en existencia</div></div>
      <RouterLink :to="{ path: '/admin/inventario', query: { lowStock: '1' } }" class="stat">
        <div class="value" :style="{ color: data.lowStockVariants > 0 ? 'var(--warn)' : undefined }">{{ data.lowStockVariants }}</div>
        <div class="label">Variantes con existencia baja</div>
      </RouterLink>
    </div>
    <div v-if="data.activeProducts === 0" class="alert alert-info">
      Primer paso: crea las categorías y registra tus primeros 30–50 productos con sus variantes y existencias.
      Consulta la guía de captura en <code>docs/user-guide</code>.
    </div>
  </div>
</template>
