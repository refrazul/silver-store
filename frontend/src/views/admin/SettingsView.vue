<script setup>
import { reactive, ref, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useShopStore } from '@/stores/shop'
import { useAsync } from '@/composables/useAsync'
import { authApi, storeApi } from '@/services/admin'
import { errorMessage } from '@/lib/api'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const auth = useAuthStore()
const shop = useShopStore()
const editable = auth.can('STORE_SETTINGS')

// --- Mi contraseña ---
const pwd = reactive({ current: '', next: '' })
const pwdMsg = ref(null)

async function changePassword() {
  try {
    await authApi.changePassword(pwd.current, pwd.next)
    pwdMsg.value = { ok: true, text: 'Contraseña actualizada.' }
    pwd.current = ''
    pwd.next = ''
  } catch (e) {
    pwdMsg.value = { ok: false, text: errorMessage(e) }
  }
}

// --- Tienda ---
const { data, error, loading } = useAsync(() => storeApi.get())
const f = reactive({ name: '', whatsappNumber: '', address: '', openingHours: '', mapsUrl: '', instagramUrl: '', lowStockThreshold: 1 })
const storeMsg = ref(null)

function fill(s) {
  Object.assign(f, {
    name: s.name,
    whatsappNumber: s.whatsappNumber ?? '',
    address: s.address ?? '',
    openingHours: s.openingHours ?? '',
    mapsUrl: s.mapsUrl ?? '',
    instagramUrl: s.instagramUrl ?? '',
    lowStockThreshold: s.lowStockThreshold,
  })
}
watch(data, (s) => s && fill(s))

async function saveStore() {
  try {
    const saved = await storeApi.update({ ...f, lowStockThreshold: Number(f.lowStockThreshold) })
    fill(saved)
    shop.store = { ...shop.store, ...saved }
    storeMsg.value = { ok: true, text: 'Datos de la tienda guardados.' }
  } catch (e) {
    storeMsg.value = { ok: false, text: errorMessage(e) }
  }
}
</script>

<template>
  <div class="page-head"><h1>Configuración</h1></div>
  <div class="stack" style="max-width: 760px">
    <form class="card stack" @submit.prevent="changePassword">
      <h3>Mi contraseña</h3>
      <div class="form-grid">
        <label>Actual
          <input v-model="pwd.current" type="password" required autocomplete="current-password" />
        </label>
        <label>Nueva (mín. 10)
          <input v-model="pwd.next" type="password" required minlength="10" autocomplete="new-password" />
        </label>
      </div>
      <div v-if="pwdMsg" class="alert" :class="pwdMsg.ok ? 'alert-ok' : 'alert-error'">{{ pwdMsg.text }}</div>
      <div><button class="btn">Cambiar contraseña</button></div>
    </form>

    <ErrorBox :error="error" />
    <p v-if="loading" class="muted small">Cargando…</p>
    <form v-if="data" class="card stack" @submit.prevent="saveStore">
      <h3>Tienda</h3>
      <fieldset :disabled="!editable" class="form-grid" style="border: none; padding: 0; margin: 0">
        <label>Nombre comercial<input v-model="f.name" required maxlength="150" /></label>
        <label>WhatsApp Business
          <input v-model="f.whatsappNumber" pattern="[0-9]{10,15}" placeholder="5215512345678" />
          <span class="hint">Con lada de país, sólo dígitos. Recibe las solicitudes de pedido.</span>
        </label>
        <label class="field-full">Dirección<textarea v-model="f.address" maxlength="500" /></label>
        <label class="field-full">Horarios
          <textarea v-model="f.openingHours" maxlength="500" placeholder="Lun a Vie 10:00–19:00&#10;Sáb 10:00–15:00" />
        </label>
        <label>Enlace a mapa<input v-model="f.mapsUrl" maxlength="500" type="url" /></label>
        <label>Instagram<input v-model="f.instagramUrl" maxlength="300" type="url" /></label>
        <label>Umbral de existencia baja
          <input v-model="f.lowStockThreshold" type="number" min="0" />
        </label>
      </fieldset>
      <div v-if="storeMsg" class="alert" :class="storeMsg.ok ? 'alert-ok' : 'alert-error'">{{ storeMsg.text }}</div>
      <div v-if="editable"><button class="btn">Guardar</button></div>
      <p v-else class="hint">Sólo el propietario puede modificar estos datos.</p>
    </form>
  </div>
</template>
