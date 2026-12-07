<script setup>
import { reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useAsync } from '@/composables/useAsync'
import { orderApi } from '@/services/admin'
import { date, money, STATUS_LABELS } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import PaginationBar from '@/components/ui/PaginationBar.vue'
import StatusBadge from '@/components/ui/StatusBadge.vue'

const FILTERS = ['', 'PENDING', 'CONFIRMED', 'PREPARING', 'READY', 'COMPLETED', 'CANCELLED', 'EXPIRED']

const route = useRoute()
const initialStatus = typeof route.query.status === 'string' && FILTERS.includes(route.query.status) ? route.query.status : ''
const q = ref('')
const filters = reactive({ status: initialStatus, search: '', page: 0 })

const { data, error, loading } = useAsync(
  () => orderApi.list({ status: filters.status, q: filters.search, page: filters.page, size: 25 }),
  () => ({ ...filters }),
)

function setStatus(s) {
  filters.page = 0
  filters.status = s
}

function search() {
  filters.page = 0
  filters.search = q.value
}
</script>

<template>
  <div class="page-head"><h1>Pedidos</h1></div>
  <div class="chips" style="margin-bottom: 1rem">
    <button v-for="s in FILTERS" :key="s || 'all'" class="chip" :class="{ active: filters.status === s }" @click="setStatus(s)">
      {{ s ? STATUS_LABELS[s] : 'Todos' }}
    </button>
  </div>
  <form class="row" style="margin-bottom: 1rem" @submit.prevent="search">
    <input v-model="q" style="max-width: 320px" placeholder="Número, cliente o teléfono" />
    <button class="btn btn-outline">Buscar</button>
  </form>
  <ErrorBox :error="error" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <template v-if="data">
    <div class="table-wrap">
      <table>
        <thead>
          <tr><th>Pedido</th><th>Fecha</th><th>Cliente</th><th>Teléfono</th><th class="num">Total</th><th>Estado</th></tr>
        </thead>
        <tbody>
          <tr v-for="o in data.content" :key="o.id">
            <td><RouterLink :to="`/admin/pedidos/${o.id}`"><strong>{{ o.orderNumber }}</strong></RouterLink></td>
            <td class="small">{{ date(o.createdAt) }}</td>
            <td>{{ o.customerName }}</td>
            <td class="small">{{ o.customerPhone }}</td>
            <td class="num">{{ money(o.total) }}</td>
            <td><StatusBadge :status="o.status" /></td>
          </tr>
          <tr v-if="data.content.length === 0"><td colspan="6" class="muted">Sin pedidos.</td></tr>
        </tbody>
      </table>
    </div>
    <PaginationBar :page="data" @change="filters.page = $event" />
  </template>
</template>
