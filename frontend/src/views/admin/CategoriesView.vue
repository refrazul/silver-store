<script setup>
import { computed, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { categoryApi } from '@/services/admin'
import { errorMessage } from '@/lib/api'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'

const auth = useAuthStore()
const { data, error, loading, reload } = useAsync(() => categoryApi.list())
const editing = ref(null)
const formError = ref(null)
const actionError = ref(null)

const canWrite = computed(() => auth.can('CATEGORY_WRITE'))
const parentName = (c) => data.value?.find((p) => p.id === c.parentId)?.name ?? '—'

function edit(c) {
  formError.value = null
  editing.value = c
    ? { id: c.id, name: c.name, slug: c.slug, description: c.description ?? '', parentId: c.parentId ?? '', active: c.active }
    : { name: '', slug: '', description: '', parentId: '', active: true }
}

async function save() {
  const e = editing.value
  formError.value = null
  const body = {
    name: e.name,
    slug: e.slug || undefined,
    description: e.description,
    parentId: e.parentId || undefined,
    active: e.active,
  }
  try {
    if (e.id) await categoryApi.update(e.id, body)
    else await categoryApi.create(body)
    editing.value = null
    await reload()
  } catch (err) {
    formError.value = errorMessage(err)
  }
}

async function remove(c) {
  if (!confirm(`¿Eliminar la categoría ${c.name}?`)) return
  actionError.value = null
  try {
    await categoryApi.remove(c.id)
    await reload()
  } catch (e) {
    actionError.value = errorMessage(e)
  }
}
</script>

<template>
  <div class="page-head">
    <h1>Categorías</h1>
    <button v-if="canWrite" class="btn" @click="edit(null)">+ Nueva categoría</button>
  </div>
  <ErrorBox :error="error ?? actionError" />
  <p v-if="loading" class="muted small">Cargando…</p>
  <div v-if="data" class="table-wrap">
    <table>
      <thead><tr><th>Nombre</th><th>Slug</th><th>Categoría madre</th><th>Estado</th><th></th></tr></thead>
      <tbody>
        <tr v-for="c in data" :key="c.id">
          <td>
            <strong>{{ c.name }}</strong>
            <div v-if="c.description" class="small muted">{{ c.description }}</div>
          </td>
          <td><code>{{ c.slug }}</code></td>
          <td>{{ parentName(c) }}</td>
          <td>
            <span v-if="c.active" class="badge badge-ok">Activa</span>
            <span v-else class="badge">Inactiva</span>
          </td>
          <td>
            <div v-if="canWrite" class="row">
              <button class="btn btn-ghost btn-sm" @click="edit(c)">Editar</button>
              <button class="btn btn-ghost btn-sm" aria-label="Eliminar" @click="remove(c)">✕</button>
            </div>
          </td>
        </tr>
        <tr v-if="data.length === 0">
          <td colspan="5" class="muted">Sugerencia: Anillos, Aretes, Collares, Pulseras, Dijes.</td>
        </tr>
      </tbody>
    </table>
  </div>

  <ModalDialog :open="editing !== null" :title="editing?.id ? 'Editar categoría' : 'Nueva categoría'" @close="editing = null">
    <form v-if="editing" class="stack" @submit.prevent="save">
      <label>Nombre<input v-model="editing.name" required maxlength="120" /></label>
      <label>Slug (URL)<input v-model="editing.slug" maxlength="140" pattern="[a-z0-9]+(-[a-z0-9]+)*" placeholder="Se genera del nombre" /></label>
      <label>Categoría madre
        <select v-model="editing.parentId">
          <option value="">Ninguna</option>
          <option v-for="c in (data ?? []).filter((x) => x.id !== editing.id)" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select>
      </label>
      <label>Descripción<textarea v-model="editing.description" maxlength="2000" /></label>
      <label class="inline"><input v-model="editing.active" type="checkbox" /> Activa</label>
      <ErrorBox :error="formError" />
      <button class="btn">Guardar</button>
    </form>
  </ModalDialog>
</template>
