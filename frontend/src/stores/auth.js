import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/services/admin'

/** Sesión del panel. El token vive en una cookie httpOnly; aquí sólo se guarda el perfil. */
export const useAuthStore = defineStore('auth', () => {
  const me = ref(null)
  const checked = ref(false)

  const isAuthenticated = computed(() => me.value !== null)
  const can = (permission) => !!me.value?.permissions.includes(permission)

  async function fetchMe() {
    try {
      me.value = await authApi.me()
    } catch {
      me.value = null
    } finally {
      checked.value = true
    }
    return me.value
  }

  async function ensureSession() {
    return checked.value ? me.value : fetchMe()
  }

  async function login(login, password) {
    const res = await authApi.login(login, password)
    me.value = res.user
    checked.value = true
    return me.value
  }

  async function logout() {
    await authApi.logout().catch(() => undefined)
    reset()
  }

  function reset() {
    me.value = null
    checked.value = true
  }

  return { me, checked, isAuthenticated, can, fetchMe, ensureSession, login, logout, reset }
})
