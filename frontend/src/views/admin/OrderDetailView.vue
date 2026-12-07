<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { orderApi } from '@/services/admin'
import { errorMessage } from '@/lib/api'
import { date, money } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import StatusBadge from '@/components/ui/StatusBadge.vue'

const ACTIONS = {
  CONFIRMED: { label: 'Confirmar y apartar', action: 'confirm', hint: 'Verifica disponibilidad y reserva las piezas.' },
  PREPARING: { label: 'Marcar en preparación', action: 'prepare', hint: '' },
  READY: { label: 'Listo para recoger', action: 'ready', hint: 'Avisa al cliente por WhatsApp.' },
  COMPLETED: { label: 'Registrar entrega', action: 'complete', hint: 'Registra la salida definitiva del inventario.' },
}

const route = useRoute()
const auth = useAuthStore()
const orderId = computed(() => Number(route.params.id))

const { data: order, error, loading } = useAsync(() => orderApi.get(orderId.value), orderId)
const busy = ref(false)
const actionError = ref(null)
const notes = ref('')

watch(order, (o) => (notes.value = o?.internalNotes ?? ''))

const canWrite = computed(() => auth.can('ORDER_WRITE'))
const nextActions = computed(() => (order.value?.availableActions ?? []).filter((a) => a !== 'CANCELLED'))
const canCancel = computed(() => (order.value?.availableActions ?? []).includes('CANCELLED'))

async function run(fn) {
  busy.value = true
  actionError.value = null
  try {
    order.value = await fn()
  } catch (e) {
    actionError.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}

function cancel() {
  const reason = prompt('Motivo de cancelación (opcional):')
  if (reason !== null) run(() => orderApi.cancel(orderId.value, reason))
}
</script>

<template>
  <p v-if="loading && !order" class="muted small">Cargando…</p>
  <ErrorBox v-else-if="!order" :error="error ?? 'Pedido no encontrado'" />
  <template v-else>
    <div class="page-head">
      <div>
        <RouterLink to="/admin/pedidos" class="small muted">← Pedidos</RouterLink>
        <h1 style="margin-top: 0.25rem">{{ order.orderNumber }}</h1>
        <div class="row small"><StatusBadge :status="order.status" /><span>Creado {{ date(order.createdAt) }}</span></div>
      </div>
      <a v-if="order.customerWhatsappUrl" class="btn btn-whatsapp" :href="order.customerWhatsappUrl" target="_blank" rel="noopener noreferrer">
        Avisar al cliente por WhatsApp
      </a>
    </div>
    <ErrorBox :error="actionError" />

    <div class="product-page" style="padding-top: 0">
      <div class="stack">
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Producto</th><th>SKU</th><th class="num">Cant.</th><th class="num">Precio</th><th class="num">Importe</th></tr>
            </thead>
            <tbody>
              <tr v-for="i in order.items" :key="i.id">
                <td>
                  {{ i.productName }}
                  <div v-if="i.variantDescription && i.variantDescription !== 'Única'" class="small muted">{{ i.variantDescription }}</div>
                </td>
                <td><code>{{ i.sku }}</code></td>
                <td class="num">{{ i.quantity }}</td>
                <td class="num">{{ money(i.unitPrice) }}</td>
                <td class="num">{{ money(i.lineTotal) }}</td>
              </tr>
              <tr>
                <td colspan="4" class="num"><strong>Total</strong></td>
                <td class="num"><strong>{{ money(order.total) }}</strong></td>
              </tr>
            </tbody>
          </table>
        </div>
        <p class="small muted">Precios congelados al momento de la solicitud.</p>

        <div v-if="canWrite && order.availableActions.length > 0" class="card stack">
          <strong>Siguiente paso</strong>
          <div class="row">
            <button v-for="a in nextActions" :key="a" class="btn" :disabled="busy" :title="ACTIONS[a]?.hint"
              @click="run(() => orderApi.action(orderId, ACTIONS[a].action))">
              {{ ACTIONS[a]?.label ?? a }}
            </button>
            <button v-if="canCancel" class="btn btn-danger" :disabled="busy" @click="cancel">Cancelar pedido</button>
          </div>
          <p v-if="order.status === 'PENDING'" class="hint">Las solicitudes pendientes no apartan inventario hasta confirmarse.</p>
        </div>
      </div>

      <div class="stack">
        <div class="card">
          <h3>Cliente</h3>
          <p style="margin: 0"><strong>{{ order.customerName }}</strong></p>
          <p class="small">{{ order.customerPhone }}</p>
          <p v-if="order.customerNotes" class="small" style="white-space: pre-line">“{{ order.customerNotes }}”</p>
        </div>
        <div class="card small">
          <dl class="specs">
            <dt>Confirmado</dt><dd>{{ date(order.confirmedAt) }}</dd>
            <dt>Entregado</dt><dd>{{ date(order.completedAt) }}</dd>
            <dt>Actualizado</dt><dd>{{ date(order.updatedAt) }}</dd>
            <template v-if="order.cancellationReason"><dt>Motivo</dt><dd>{{ order.cancellationReason }}</dd></template>
          </dl>
        </div>
        <form v-if="canWrite" class="card stack" @submit.prevent="run(() => orderApi.notes(orderId, notes))">
          <label>Notas internas
            <textarea v-model="notes" maxlength="2000" />
          </label>
          <button class="btn btn-outline btn-sm" :disabled="busy">Guardar notas</button>
        </form>
      </div>
    </div>
  </template>
</template>
