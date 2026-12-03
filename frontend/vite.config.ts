import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const rewrite = (path: string) => path.replace(/^\/api/, '')

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      '/api/': { target: 'http://127.0.0.1:8080', rewrite },
    },
  },
})
