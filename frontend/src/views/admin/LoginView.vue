<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/lib/api'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const login = ref('')
const password = ref('')
const error = ref(null)
const busy = ref(false)

async function submit() {
  busy.value = true
  error.value = null
  try {
    await auth.login(login.value, password.value)
    const next = typeof route.query.next === 'string' ? route.query.next : ''
    router.replace(next.startsWith('/admin') && !next.startsWith('//') ? next : '/admin/dashboard')
  } catch (e) {
    error.value = errorMessage(e)
    busy.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <form class="card login-card stack" @submit.prevent="submit">
      <div>
        <div class="brand">Silver Store</div>
        <p class="muted small">Panel administrativo</p>
      </div>
      <label>Usuario o correo
        <input v-model="login" required autocomplete="username" />
      </label>
      <label>Contraseña
        <input v-model="password" required type="password" autocomplete="current-password" />
      </label>
      <ErrorBox :error="error" />
      <button class="btn btn-block" :disabled="busy">{{ busy ? 'Entrando…' : 'Entrar' }}</button>
    </form>
  </div>
</template>
