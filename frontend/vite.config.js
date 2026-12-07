import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// En desarrollo Vite reenvía /api, /media, /sitemap.xml y /robots.txt al backend para trabajar en el mismo origen
// (la cookie de sesión es SameSite=Strict). En producción lo hace el Nginx del contenedor del frontend.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const backend = env.BACKEND_URL || 'http://localhost:8080'
  const proxy = Object.fromEntries(
    ['/api', '/media', '/sitemap.xml', '/robots.txt'].map((path) => [path, { target: backend, changeOrigin: false, xfwd: true }]),
  )
  return {
    plugins: [vue()],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    server: { port: 3000, proxy },
    preview: { port: 3000, proxy },
  }
})
