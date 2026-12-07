<script setup>
import { reactive, ref } from 'vue'
import { useCartStore } from '@/stores/cart'
import { catalogApi } from '@/services/catalog'
import { errorMessage } from '@/lib/api'
import { money } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'

/** Lista de productos seleccionados → solicitud registrada → mensaje de WhatsApp. */
const cart = useCartStore()
const form = reactive({ name: '', phone: '', notes: '' })
const sending = ref(false)
const error = ref(null)
const created = ref(null)

async function submit() {
  sending.value = true
  error.value = null
  try {
    const order = await catalogApi.createOrder({
      customerName: form.name,
      customerPhone: form.phone,
      notes: form.notes,
      items: cart.items.map((i) => ({ variantId: i.variantId, quantity: i.quantity })),
    })
    created.value = order
    cart.clear()
    if (order.whatsappUrl) window.open(order.whatsappUrl, '_blank', 'noopener')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="container section">
    <h1>Mi lista</h1>

    <div v-if="created" class="card stack" style="max-width: 640px">
      <h2>¡Solicitud registrada!</h2>
      <p>Tu número de pedido es <strong>{{ created.orderNumber }}</strong> por {{ money(created.total) }}.</p>
      <p class="muted">Envía el mensaje por WhatsApp para que confirmemos disponibilidad. Tus piezas se apartan cuando confirmamos.</p>
      <a v-if="created.whatsappUrl" class="btn btn-whatsapp" :href="created.whatsappUrl" target="_blank" rel="noopener noreferrer">Abrir WhatsApp</a>
      <pre v-else class="card small" style="white-space: pre-wrap">{{ created.message }}</pre>
      <RouterLink to="/catalogo">Seguir viendo el catálogo</RouterLink>
    </div>

    <div v-else-if="cart.items.length === 0" class="stack">
      <p class="muted">Tu lista está vacía.</p>
      <RouterLink class="btn" to="/catalogo" style="align-self: flex-start">Explorar catálogo</RouterLink>
    </div>

    <div v-else class="product-page" style="padding-top: 0">
      <div class="stack">
        <div v-for="i in cart.items" :key="i.variantId" class="card row">
          <img v-if="i.imageUrl" :src="i.imageUrl" alt="" class="thumb" />
          <div v-else class="thumb" />
          <div class="grow">
            <RouterLink :to="`/producto/${i.productSlug}`"><strong>{{ i.productName }}</strong></RouterLink>
            <div v-if="i.variantName !== 'Única'" class="small muted">{{ i.variantName }}</div>
            <div class="small">{{ money(i.unitPrice) }}</div>
          </div>
          <div class="qty">
            <button type="button" aria-label="Menos" @click="cart.setQuantity(i.variantId, i.quantity - 1)">−</button>
            <span>{{ i.quantity }}</span>
            <button type="button" aria-label="Más" :disabled="i.quantity >= i.maxAvailable" @click="cart.setQuantity(i.variantId, i.quantity + 1)">+</button>
          </div>
          <strong style="min-width: 90px; text-align: right">{{ money(i.unitPrice * i.quantity) }}</strong>
        </div>
        <div class="row between">
          <button class="btn btn-ghost btn-sm" @click="cart.clear()">Vaciar lista</button>
          <div style="font-size: 1.25rem">Total: <strong>{{ money(cart.total) }}</strong></div>
        </div>
      </div>

      <form class="card stack" @submit.prevent="submit">
        <h2>Enviar solicitud</h2>
        <p class="small muted">Registramos tu pedido y abrimos WhatsApp con el mensaje listo. Pagas al recoger.</p>
        <label>Nombre
          <input v-model="form.name" required maxlength="150" autocomplete="name" />
        </label>
        <label>WhatsApp / teléfono
          <input v-model="form.phone" required type="tel" pattern="[0-9+ \(\)\-]{10,20}" autocomplete="tel" placeholder="55 1234 5678" />
        </label>
        <label>Notas (opcional)
          <textarea v-model="form.notes" maxlength="1000" placeholder="Ej. es para regalo, horario en que pasarías…" />
        </label>
        <ErrorBox :error="error" />
        <button class="btn btn-whatsapp" :disabled="sending">{{ sending ? 'Enviando…' : 'Enviar por WhatsApp' }}</button>
      </form>
    </div>
  </div>
</template>
