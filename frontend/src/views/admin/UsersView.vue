<script setup>
import { computed, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { userApi } from '@/services/admin'
import { errorMessage } from '@/lib/api'
import { date, ROLE_LABELS } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'

const auth = useAuthStore()
const users = useAsync(() => userApi.list())
const roles = useAsync(() => userApi.roles())
const form = ref(null)
const formError = ref(null)
const notice = ref(null)

const privileged = computed(() => auth.can('USER_MANAGE_PRIVILEGED'))
const isPrivilegedRole = (name) => name === 'OWNER' || name === 'MANAGER'

function create() {
  formError.value = null
  form.value = { username: '', email: '', fullName: '', password: '', active: true, roles: [] }
}

function edit(u) {
  formError.value = null
  form.value = { id: u.id, username: u.username, email: u.email, fullName: u.fullName, password: '', active: u.active, roles: [...u.roles] }
}

async function save() {
  const f = form.value
  formError.value = null
  try {
    if (f.id) {
      await userApi.update(f.id, { email: f.email, fullName: f.fullName, active: f.active, roles: f.roles })
    } else {
      await userApi.create({ username: f.username, email: f.email, fullName: f.fullName, password: f.password, roles: f.roles })
    }
    form.value = null
    await users.reload()
  } catch (e) {
    formError.value = errorMessage(e)
  }
}

async function resetPassword(u) {
  const pwd = prompt(`Nueva contraseña para ${u.username} (mínimo 10 caracteres):`)
  if (!pwd) return
  try {
    await userApi.resetPassword(u.id, pwd)
    notice.value = `Contraseña de ${u.username} actualizada.`
  } catch (e) {
    notice.value = errorMessage(e)
  }
}

async function unlock(u) {
  try {
    await userApi.unlock(u.id)
    await users.reload()
  } catch (e) {
    notice.value = errorMessage(e)
  }
}
</script>

<template>
  <div class="page-head">
    <h1>Usuarios</h1>
    <button class="btn" @click="create">+ Nuevo usuario</button>
  </div>
  <p class="muted small">Cada persona debe tener su propia cuenta: todas las operaciones quedan registradas a su nombre.</p>
  <div v-if="notice" class="alert alert-info">{{ notice }}</div>
  <ErrorBox :error="users.error.value" />
  <p v-if="users.loading.value" class="muted small">Cargando…</p>
  <div v-if="users.data.value" class="table-wrap">
    <table>
      <thead><tr><th>Nombre</th><th>Usuario</th><th>Roles</th><th>Último acceso</th><th>Estado</th><th></th></tr></thead>
      <tbody>
        <tr v-for="u in users.data.value" :key="u.id">
          <td><strong>{{ u.fullName }}</strong><div class="small muted">{{ u.email }}</div></td>
          <td><code>{{ u.username }}</code></td>
          <td><span v-for="r in u.roles" :key="r" class="badge badge-info" style="margin-right: 4px">{{ ROLE_LABELS[r] ?? r }}</span></td>
          <td class="small">{{ date(u.lastLoginAt) }}</td>
          <td>
            <span v-if="u.active" class="badge badge-ok">Activo</span>
            <span v-else class="badge">Inactivo</span>
            <span v-if="u.locked" class="badge badge-danger" style="margin-left: 4px">Bloqueado</span>
          </td>
          <td>
            <div class="row" style="flex-wrap: nowrap">
              <button class="btn btn-ghost btn-sm" @click="edit(u)">Editar</button>
              <button class="btn btn-ghost btn-sm" @click="resetPassword(u)">Contraseña</button>
              <button v-if="u.locked" class="btn btn-ghost btn-sm" @click="unlock(u)">Desbloquear</button>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>

  <ModalDialog :open="form !== null" :title="form?.id ? 'Editar usuario' : 'Nuevo usuario'" @close="form = null">
    <form v-if="form" class="stack" @submit.prevent="save">
      <label v-if="!form.id">Usuario
        <input v-model="form.username" required minlength="3" maxlength="100" pattern="[a-zA-Z0-9._\-]+" />
      </label>
      <label>Nombre completo
        <input v-model="form.fullName" required maxlength="150" />
      </label>
      <label>Correo
        <input v-model="form.email" required type="email" maxlength="150" />
      </label>
      <label v-if="!form.id">Contraseña inicial
        <input v-model="form.password" required type="password" minlength="10" maxlength="200" autocomplete="new-password" />
      </label>
      <fieldset class="stack" style="border: 1px solid var(--line); border-radius: 8px; gap: 0.4rem">
        <legend class="small">Roles</legend>
        <label v-for="r in roles.data.value ?? []" :key="r.id" class="inline" :title="r.permissions.join(', ')">
          <input v-model="form.roles" type="checkbox" :value="r.name" :disabled="isPrivilegedRole(r.name) && !privileged" />
          <span><strong>{{ ROLE_LABELS[r.name] ?? r.name }}</strong> <span class="muted small">— {{ r.description }}</span></span>
        </label>
      </fieldset>
      <label v-if="form.id && form.id !== auth.me?.id" class="inline">
        <input v-model="form.active" type="checkbox" />
        Cuenta activa
      </label>
      <ErrorBox :error="formError" />
      <button class="btn" :disabled="form.roles.length === 0">Guardar</button>
    </form>
  </ModalDialog>
</template>
