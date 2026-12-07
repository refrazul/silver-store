import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { setUnauthorizedHandler } from '@/lib/api'
import { setPageMeta } from '@/lib/seo'
import StoreLayout from '@/components/store/StoreLayout.vue'
import AdminLayout from '@/components/admin/AdminLayout.vue'

const routes = [
  {
    path: '/',
    component: StoreLayout,
    children: [
      { path: '', name: 'home', component: () => import('@/views/store/HomeView.vue') },
      { path: 'catalogo', name: 'catalog', component: () => import('@/views/store/CatalogView.vue'), meta: { title: 'Catálogo' } },
      { path: 'categorias/:slug', name: 'category', component: () => import('@/views/store/CategoryView.vue') },
      { path: 'producto/:slug', name: 'product', component: () => import('@/views/store/ProductView.vue') },
      { path: 'lista', name: 'list', component: () => import('@/views/store/ListView.vue'), meta: { title: 'Mi lista', noindex: true } },
    ],
  },
  {
    path: '/admin/login',
    name: 'login',
    component: () => import('@/views/admin/LoginView.vue'),
    meta: { title: 'Iniciar sesión', noindex: true },
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, noindex: true },
    children: [
      { path: '', redirect: { name: 'dashboard' } },
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/admin/DashboardView.vue'), meta: { title: 'Resumen' } },
      { path: 'productos', name: 'products', component: () => import('@/views/admin/ProductsView.vue'), meta: { title: 'Productos', permission: 'CATALOG_READ' } },
      { path: 'productos/nuevo', name: 'product-new', component: () => import('@/views/admin/ProductNewView.vue'), meta: { title: 'Nuevo producto', permission: 'PRODUCT_WRITE' } },
      { path: 'productos/:id(\\d+)', name: 'product-edit', component: () => import('@/views/admin/ProductEditView.vue'), meta: { title: 'Producto', permission: 'CATALOG_READ' } },
      { path: 'categorias', name: 'categories', component: () => import('@/views/admin/CategoriesView.vue'), meta: { title: 'Categorías', permission: 'CATALOG_READ' } },
      { path: 'inventario', name: 'inventory', component: () => import('@/views/admin/InventoryView.vue'), meta: { title: 'Inventario', permission: 'INVENTORY_READ' } },
      { path: 'pedidos', name: 'orders', component: () => import('@/views/admin/OrdersView.vue'), meta: { title: 'Pedidos', permission: 'ORDER_READ' } },
      { path: 'pedidos/:id(\\d+)', name: 'order', component: () => import('@/views/admin/OrderDetailView.vue'), meta: { title: 'Pedido', permission: 'ORDER_READ' } },
      { path: 'usuarios', name: 'users', component: () => import('@/views/admin/UsersView.vue'), meta: { title: 'Usuarios', permission: 'USER_MANAGE' } },
      { path: 'auditoria', name: 'audit', component: () => import('@/views/admin/AuditView.vue'), meta: { title: 'Auditoría', permission: 'AUDIT_READ' } },
      { path: 'configuracion', name: 'settings', component: () => import('@/views/admin/SettingsView.vue'), meta: { title: 'Configuración' } },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    component: StoreLayout,
    children: [{ path: '', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { title: 'Página no encontrada', noindex: true } }],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, saved) {
    if (saved) return saved
    if (to.path === from.path) return false
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.matched.some((r) => r.meta.requiresAuth)) {
    const me = await auth.ensureSession()
    if (!me) return { name: 'login', query: { next: to.fullPath } }
    const permission = to.meta.permission
    if (permission && !auth.can(permission)) return { name: 'dashboard' }
  }
  if (to.name === 'login' && (await auth.ensureSession())) {
    return typeof to.query.next === 'string' && to.query.next.startsWith('/admin') ? to.query.next : { name: 'dashboard' }
  }
  return true
})

// Las vistas con datos (producto, categoría) actualizan el título al cargar; aquí va el valor por defecto.
router.afterEach((to) => {
  setPageMeta({ title: to.meta.title, noindex: !!to.meta.noindex })
})

// Sesión vencida mientras se usa el panel → volver al login conservando la ruta.
setUnauthorizedHandler(() => {
  const current = router.currentRoute.value
  if (!current.path.startsWith('/admin') || current.name === 'login') return
  useAuthStore().reset()
  router.replace({ name: 'login', query: { next: current.fullPath } })
})

export default router
