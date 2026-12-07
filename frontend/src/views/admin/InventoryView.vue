<script setup>
import { reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { inventoryApi } from '@/services/admin'
import { date, MOVEMENT_LABELS } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import PaginationBar from '@/components/ui/PaginationBar.vue'
import StockBadge from '@/components/ui/StockBadge.vue'
import MovementForm from '@/components/admin/MovementForm.vue'

const auth = useAuthStore()
const route = useRoute()

const tab = ref('stock')
const q = ref('')
const stockFilters = reactive({ search: '', lowStock: Boolean(route.query.lowStock), page: 0 })
const historyFilters = reactive({ variant: null, page: 0 })
const movementFor = ref(null)

const stock = useAsync(
  () => inventoryApi.list({ q: stockFilters.search, lowStock: stockFilters.lowStock || undefined, page: stockFilters.page, size: 50 }),
  () => ({ ...stockFilters }),
)
const history = useAsync(
  () => inventoryApi.movements({ variantId: historyFilters.variant?.variantId, page: historyFilters.page, size: 50 }),
  () => [historyFilters.variant?.variantId, historyFilters.page],
)

const isOut = (m) => m.type === 'SALE' || m.type === 'ADJUSTMENT_OUT'

function search() {
  stockFilters.page = 0
  stockFilters.search = q.value
}

function showHistory(row) {
  historyFilters.variant = row
  historyFilters.page = 0
  tab.value = 'history'
}

async function movementDone() {
  movementFor.value = null
  await Promise.all([stock.reload(), history.reload()])
}
</script>

<template>
  <div class="page-head"><h1>Inventario</h1></div>
  <p class="muted small">
    Disponible = existencia − reservado. Las existencias sólo cambian mediante movimientos registrados;
    las correcciones se hacen con un ajuste compensatorio.
  </p>
  <div class="tabs">
    <button :class="{ active: tab === 'stock' }" @click="tab = 'stock'">Existencias</button>
    <button :class="{ active: tab === 'history' }" @click="tab = 'history'">
      Historial{{ historyFilters.variant ? `: ${historyFilters.variant.sku}` : '' }}
    </button>
  </div>

  <template v-if="tab === 'stock'">
    <form class="row" style="margin-bottom: 1rem" @submit.prevent="search">
      <input v-model="q" style="max-width: 320px" placeholder="Buscar producto o SKU" />
      <label class="inline"><input v-model="stockFilters.lowStock" type="checkbox" @change="stockFilters.page = 0" /> Sólo existencias bajas</label>
      <button class="btn btn-outline">Buscar</button>
    </form>
    <ErrorBox :error="stock.error.value" />
    <p v-if="stock.loading.value" class="muted small">Cargando…</p>
    <template v-if="stock.data.value">
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>SKU</th><th>Producto</th><th>Variante</th><th class="num">Existencia</th>
              <th class="num">Reservado</th><th>Disponible</th><th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="r in stock.data.value.content" :key="r.variantId" :style="{ opacity: r.variantActive && r.productActive ? 1 : 0.55 }">
              <td><code>{{ r.sku }}</code></td>
              <td><RouterLink :to="`/admin/productos/${r.productId}`">{{ r.productName }}</RouterLink></td>
              <td>{{ r.variantName }}</td>
              <td class="num">{{ r.onHand }}</td>
              <td class="num">{{ r.reserved }}</td>
              <td><StockBadge :available="r.onHand - r.reserved" /></td>
              <td>
                <div class="row" style="flex-wrap: nowrap">
                  <button v-if="auth.can('INVENTORY_WRITE')" class="btn btn-outline btn-sm" @click="movementFor = r">Movimiento</button>
                  <button class="btn btn-ghost btn-sm" @click="showHistory(r)">Historial</button>
                </div>
              </td>
            </tr>
            <tr v-if="stock.data.value.content.length === 0"><td colspan="7" class="muted">Sin resultados.</td></tr>
          </tbody>
        </table>
      </div>
      <PaginationBar :page="stock.data.value" @change="stockFilters.page = $event" />
    </template>
  </template>

  <template v-if="tab === 'history'">
    <div v-if="historyFilters.variant" class="row" style="margin-bottom: 1rem">
      <span>Mostrando {{ historyFilters.variant.sku }} · {{ historyFilters.variant.productName }}</span>
      <button class="btn btn-ghost btn-sm" @click="historyFilters.variant = null; historyFilters.page = 0">Ver todo</button>
    </div>
    <ErrorBox :error="history.error.value" />
    <template v-if="history.data.value">
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Fecha</th><th>SKU</th><th>Producto</th><th>Movimiento</th><th class="num">Cantidad</th>
              <th class="num">Saldo</th><th>Motivo / referencia</th><th>Usuario</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="m in history.data.value.content" :key="m.id">
              <td class="small">{{ date(m.createdAt) }}</td>
              <td><code>{{ m.sku }}</code></td>
              <td>{{ m.productName }}<div class="small muted">{{ m.variantName }}</div></td>
              <td>{{ MOVEMENT_LABELS[m.type] ?? m.type }}</td>
              <td class="num" :style="{ color: isOut(m) ? 'var(--danger)' : 'var(--ok)' }">{{ isOut(m) ? '−' : '+' }}{{ m.quantity }}</td>
              <td class="num">{{ m.balanceAfter }}</td>
              <td class="small">
                {{ m.reason }}
                <RouterLink v-if="m.referenceType === 'ORDER' && m.referenceId" :to="`/admin/pedidos/${m.referenceId}`">Pedido #{{ m.referenceId }}</RouterLink>
              </td>
              <td class="small">{{ m.userName ?? '—' }}</td>
            </tr>
            <tr v-if="history.data.value.content.length === 0"><td colspan="8" class="muted">Sin movimientos.</td></tr>
          </tbody>
        </table>
      </div>
      <PaginationBar :page="history.data.value" @change="historyFilters.page = $event" />
    </template>
  </template>

  <ModalDialog :open="movementFor !== null" title="Movimiento de inventario" @close="movementFor = null">
    <MovementForm v-if="movementFor" :key="movementFor.variantId" :variant-id="movementFor.variantId"
      :label="`${movementFor.sku} · ${movementFor.productName} (${movementFor.variantName}) — existencia ${movementFor.onHand}, reservado ${movementFor.reserved}`"
      @done="movementDone" />
  </ModalDialog>
</template>
