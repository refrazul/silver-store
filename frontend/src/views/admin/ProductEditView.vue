<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAsync } from '@/composables/useAsync'
import { categoryApi, productApi } from '@/services/admin'
import { errorMessage } from '@/lib/api'
import { money } from '@/lib/format'
import ErrorBox from '@/components/ui/ErrorBox.vue'
import ModalDialog from '@/components/ui/ModalDialog.vue'
import StockBadge from '@/components/ui/StockBadge.vue'
import ProductForm from '@/components/admin/ProductForm.vue'
import VariantForm from '@/components/admin/VariantForm.vue'
import ImageManager from '@/components/admin/ImageManager.vue'
import MovementForm from '@/components/admin/MovementForm.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const productId = computed(() => Number(route.params.id))
const tab = ref('variants')
const variantModal = ref({ open: false, variant: null })
const movementFor = ref(null)
const actionError = ref(null)
const saved = ref(false)

const { data: product, error, loading, reload } = useAsync(() => productApi.get(productId.value), productId)
const { data: categories } = useAsync(() => categoryApi.list())

const canWrite = computed(() => auth.can('PRODUCT_WRITE'))
const totalOnHand = computed(() => product.value?.variants.reduce((s, v) => s + v.onHand, 0) ?? 0)
const totalAvailable = computed(() => product.value?.variants.reduce((s, v) => s + v.available, 0) ?? 0)
const nextSku = computed(() =>
  product.value ? `${product.value.sku}-${String(product.value.variants.length + 1).padStart(2, '0')}` : '',
)

async function removeVariant(v) {
  if (!confirm(`¿Eliminar la variante ${v.sku}? Si tiene historial, desactívala en su lugar.`)) return
  actionError.value = null
  try {
    await productApi.removeVariant(productId.value, v.id)
    await reload()
  } catch (e) {
    actionError.value = errorMessage(e)
  }
}

async function removeProduct() {
  if (!confirm('¿Eliminar el producto? Sólo es posible si nunca tuvo movimientos ni pedidos.')) return
  actionError.value = null
  try {
    await productApi.remove(productId.value)
    router.push('/admin/productos')
  } catch (e) {
    actionError.value = errorMessage(e)
  }
}

async function saveProduct(input) {
  await productApi.update(productId.value, input)
  saved.value = true
  await reload()
}

async function saveVariant(v) {
  const current = variantModal.value.variant
  if (current) await productApi.updateVariant(productId.value, current.id, v)
  else await productApi.createVariant(productId.value, v)
  variantModal.value = { open: false, variant: null }
  await reload()
}

async function movementDone() {
  movementFor.value = null
  await reload()
}
</script>

<template>
  <p v-if="loading && !product" class="muted small">Cargando…</p>
  <ErrorBox v-else-if="!product" :error="error ?? 'Producto no encontrado'" />
  <template v-else>
    <div class="page-head">
      <div>
        <RouterLink to="/admin/productos" class="small muted">← Productos</RouterLink>
        <h1 style="margin-top: 0.25rem">{{ product.name }}</h1>
        <div class="row small">
          <code>{{ product.sku }}</code>
          <span>{{ product.categoryName }}</span>
          <span>{{ money(product.basePrice) }}</span>
          <span v-if="product.active" class="badge badge-ok">Publicado</span>
          <span v-else class="badge">Inactivo</span>
          <span>{{ totalAvailable }} disponibles de {{ totalOnHand }} piezas</span>
        </div>
      </div>
      <a v-if="product.active" class="btn btn-outline" :href="`/producto/${product.slug}`" target="_blank">Ver en tienda ↗</a>
    </div>

    <div class="tabs" role="tablist">
      <button :class="{ active: tab === 'variants' }" @click="tab = 'variants'">Variantes y existencias</button>
      <button :class="{ active: tab === 'images' }" @click="tab = 'images'">Fotografías ({{ product.images.length }})</button>
      <button :class="{ active: tab === 'data' }" @click="tab = 'data'">Datos del producto</button>
    </div>
    <ErrorBox :error="actionError" />

    <div v-if="tab === 'variants'" class="stack">
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>SKU</th><th>Variante</th><th class="num">Precio</th><th class="num">Existencia</th>
              <th class="num">Reservado</th><th>Disponible</th><th>Estado</th><th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="v in product.variants" :key="v.id">
              <td><code>{{ v.sku }}</code></td>
              <td>{{ v.variantName }}</td>
              <td class="num">{{ money(v.effectivePrice) }}</td>
              <td class="num">{{ v.onHand }}</td>
              <td class="num">{{ v.reserved }}</td>
              <td><StockBadge :available="v.available" /></td>
              <td>
                <span v-if="v.active" class="badge badge-ok">Activa</span>
                <span v-else class="badge">Inactiva</span>
              </td>
              <td>
                <div class="row" style="flex-wrap: nowrap">
                  <button v-if="auth.can('INVENTORY_WRITE')" class="btn btn-outline btn-sm" @click="movementFor = v">Movimiento</button>
                  <button v-if="canWrite" class="btn btn-ghost btn-sm" @click="variantModal = { open: true, variant: v }">Editar</button>
                  <button v-if="canWrite" class="btn btn-ghost btn-sm" aria-label="Eliminar" @click="removeVariant(v)">✕</button>
                </div>
              </td>
            </tr>
            <tr v-if="product.variants.length === 0">
              <td colspan="8" class="muted">Agrega al menos una variante para registrar existencias.</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="canWrite">
        <button class="btn" @click="variantModal = { open: true, variant: null }">+ Agregar variante</button>
      </div>
    </div>

    <ImageManager v-if="tab === 'images'" :product-id="productId" :product-name="product.name" :images="product.images"
      :can-edit="auth.can('MEDIA_WRITE')" @change="reload" />

    <div v-if="tab === 'data' && categories" class="stack">
      <div v-if="saved" class="alert alert-ok">Cambios guardados.</div>
      <ProductForm v-if="canWrite" :key="product.updatedAt" :initial="product" :categories="categories" submit-label="Guardar cambios" :on-save="saveProduct" />
      <p v-else class="muted">Sólo lectura.</p>
      <div v-if="canWrite">
        <button class="btn btn-danger btn-sm" @click="removeProduct">Eliminar producto</button>
      </div>
    </div>

    <ModalDialog :open="variantModal.open" :title="variantModal.variant ? `Editar ${variantModal.variant.sku}` : 'Nueva variante'"
      @close="variantModal = { open: false, variant: null }">
      <VariantForm :key="variantModal.variant?.id ?? 'new'" :initial="variantModal.variant" :suggested-sku="nextSku"
        :can-set-stock="auth.can('INVENTORY_WRITE')" :on-save="saveVariant" />
    </ModalDialog>

    <ModalDialog :open="movementFor !== null" title="Movimiento de inventario" @close="movementFor = null">
      <MovementForm v-if="movementFor" :key="movementFor.id" :variant-id="movementFor.id"
        :label="`${movementFor.sku} · ${movementFor.variantName} — existencia ${movementFor.onHand}, reservado ${movementFor.reserved}`"
        @done="movementDone" />
    </ModalDialog>
  </template>
</template>
