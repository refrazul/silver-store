<script setup>
import { reactive } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { auditApi, userApi } from '@/services/admin'
import { date } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import PaginationBar from '@/components/ui/PaginationBar.vue'

const ENTITIES = ['', 'PRODUCT', 'VARIANT', 'CATEGORY', 'ORDER', 'USER', 'STORE']

const auth = useAuthStore()
const filters = reactive({ entityType: '', page: 0 })
const { data, error, loading } = useAsync(() => auditApi.list({ ...filters }), () => ({ ...filters }))
const users = useAsync(() => (auth.can('USER_MANAGE') ? userApi.list() : Promise.resolve([])))

const userName = (id) => users.data.value?.find((u) => u.id === id)?.fullName ?? (id ? `#${id}` : 'Sistema / cliente')
</script>

<template>
  <div class="page-head">
    <h1>Auditoría</h1>
    <select v-model="filters.entityType" style="width: 200px" @change="filters.page = 0">
      <option v-for="e in ENTITIES" :key="e" :value="e">{{ e || 'Todas las entidades' }}</option>
    </select>
  </div>
  <ErrorBox :error="error" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <template v-if="data">
    <div class="table-wrap">
      <table>
        <thead><tr><th>Fecha</th><th>Usuario</th><th>Acción</th><th>Entidad</th><th>Detalle</th></tr></thead>
        <tbody>
          <tr v-for="a in data.content" :key="a.id">
            <td class="small">{{ date(a.createdAt) }}</td>
            <td>{{ userName(a.userId) }}</td>
            <td><code>{{ a.action }}</code></td>
            <td class="small">{{ a.entityType }} {{ a.entityId ? `#${a.entityId}` : '' }}</td>
            <td class="small"><code>{{ a.details ? JSON.stringify(a.details) : '' }}</code></td>
          </tr>
          <tr v-if="data.content.length === 0"><td colspan="5" class="muted">Sin registros.</td></tr>
        </tbody>
      </table>
    </div>
    <PaginationBar :page="data" @change="filters.page = $event" />
  </template>
</template>
