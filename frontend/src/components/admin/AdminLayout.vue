<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ROLE_LABELS } from '@/lib/format'

const NAV = [
  { to: '/admin/dashboard', label: 'Resumen' },
  { to: '/admin/pedidos', label: 'Pedidos', permission: 'ORDER_READ' },
  { to: '/admin/productos', label: 'Productos', permission: 'CATALOG_READ' },
  { to: '/admin/categorias', label: 'Categorías', permission: 'CATALOG_READ' },
  { to: '/admin/inventario', label: 'Inventario', permission: 'INVENTORY_READ' },
  { to: '/admin/usuarios', label: 'Usuarios', permission: 'USER_MANAGE' },
  { to: '/admin/auditoria', label: 'Auditoría', permission: 'AUDIT_READ' },
  { to: '/admin/configuracion', label: 'Configuración' },
]

const auth = useAuthStore()
const router = useRouter()

const nav = computed(() => NAV.filter((n) => !n.permission || auth.can(n.permission)))
const roles = computed(() => (auth.me?.roles ?? []).map((r) => ROLE_LABELS[r] ?? r).join(', '))

async function logout() {
  await auth.logout()
  router.replace({ name: 'login' })
}
</script>

<template>
  <div v-if="auth.me" class="admin-shell">
    <aside class="admin-side">
      <RouterLink to="/" class="brand">Silver Store</RouterLink>
      <RouterLink v-for="n in nav" :key="n.to" :to="n.to" active-class="active">{{ n.label }}</RouterLink>
      <div class="who">
        <div style="color: #fff">{{ auth.me.fullName }}</div>
        <div>{{ roles }}</div>
        <button class="btn btn-ghost btn-sm" style="color: #c9ced5; padding-left: 0" @click="logout">Cerrar sesión</button>
      </div>
    </aside>
    <main class="admin-main">
      <RouterView />
    </main>
  </div>
</template>
