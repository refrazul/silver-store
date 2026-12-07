<script setup>
import { reactive, ref } from 'vue'
import { errorMessage } from '@/lib/api'
import ErrorBox from '@/components/ui/ErrorBox.vue'

const props = defineProps({
  initial: { type: Object, default: null },
  categories: { type: Array, required: true },
  canSetStock: { type: Boolean, default: false },
  submitLabel: { type: String, required: true },
  /** async (input) => void */
  onSave: { type: Function, required: true },
})

const isNew = !props.initial
const i = props.initial
const f = reactive({
  categoryId: i?.categoryId ?? props.categories[0]?.id ?? 0,
  sku: i?.sku ?? '',
  name: i?.name ?? '',
  slug: i?.slug ?? '',
  description: i?.description ?? '',
  material: i?.material ?? 'Plata 925',
  finish: i?.finish ?? '',
  supplier: i?.supplier ?? '',
  weightGrams: i?.weightGrams?.toString() ?? '',
  basePrice: i?.basePrice?.toString() ?? '',
  active: i?.active ?? true,
  featured: i?.featured ?? false,
  hasVariants: false,
  initialStock: '1',
})
const error = ref(null)
const busy = ref(false)

async function submit() {
  busy.value = true
  error.value = null
  try {
    await props.onSave({
      categoryId: Number(f.categoryId),
      sku: f.sku,
      name: f.name,
      slug: isNew ? undefined : f.slug,
      description: f.description,
      material: f.material,
      finish: f.finish,
      supplier: f.supplier,
      weightGrams: f.weightGrams ? Number(f.weightGrams) : null,
      basePrice: Number(f.basePrice),
      active: f.active,
      featured: f.featured,
      defaultVariant: isNew && !f.hasVariants ? { initialStock: props.canSetStock ? Number(f.initialStock || 0) : 0 } : null,
    })
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div v-if="categories.length === 0" class="alert alert-info">
    Primero crea al menos una categoría en <RouterLink to="/admin/categorias">Categorías</RouterLink>.
  </div>
  <form v-else class="card stack" @submit.prevent="submit">
    <div class="form-grid">
      <label>Código (SKU)
        <input v-model="f.sku" required maxlength="80" pattern="[A-Za-z0-9._\-]+" placeholder="ANI-0001" />
      </label>
      <label class="field-full">Nombre comercial
        <input v-model="f.name" required maxlength="180" placeholder="Anillo corazón" />
      </label>
      <label>Categoría
        <select v-model="f.categoryId">
          <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}{{ c.active ? '' : ' (inactiva)' }}</option>
        </select>
      </label>
      <label>Precio de venta (MXN)
        <input v-model="f.basePrice" required type="number" min="0" step="0.01" />
      </label>
      <label>Material
        <input v-model="f.material" maxlength="80" placeholder="Plata 925" />
      </label>
      <label>Acabado
        <input v-model="f.finish" maxlength="80" placeholder="Brillante" />
      </label>
      <label>Peso (g)
        <input v-model="f.weightGrams" type="number" min="0.001" step="0.001" />
      </label>
      <label>Marca / proveedor
        <input v-model="f.supplier" maxlength="120" />
      </label>
      <label v-if="!isNew">Slug (URL)
        <input v-model="f.slug" maxlength="200" pattern="[a-z0-9]+(-[a-z0-9]+)*" />
      </label>
      <label class="field-full">Descripción
        <textarea v-model="f.description" maxlength="5000" placeholder="Características verificadas: medidas, piedra, cierre…" />
      </label>
      <label class="inline"><input v-model="f.active" type="checkbox" /> Publicado en el catálogo</label>
      <label class="inline"><input v-model="f.featured" type="checkbox" /> Destacado</label>
    </div>

    <div v-if="isNew" class="card" style="background: #fbfaf8; box-shadow: none">
      <label class="inline">
        <input v-model="f.hasVariants" type="checkbox" />
        Este producto tiene variantes (tallas, modelos o acabados)
      </label>
      <p v-if="f.hasVariants" class="hint" style="margin-top: 0.5rem">Después de guardar podrás agregar cada variante con su SKU y existencia.</p>
      <label v-else-if="canSetStock" style="margin-top: 0.75rem; max-width: 220px">Existencia inicial
        <input v-model="f.initialStock" type="number" min="0" max="100000" />
        <span class="hint">Se registra como movimiento "Existencia inicial".</span>
      </label>
      <p v-else class="hint" style="margin-top: 0.5rem">Se creará la variante única sin existencia (requiere permiso de inventario).</p>
    </div>

    <ErrorBox :error="error" />
    <div class="row"><button class="btn" :disabled="busy">{{ busy ? 'Guardando…' : submitLabel }}</button></div>
  </form>
</template>
