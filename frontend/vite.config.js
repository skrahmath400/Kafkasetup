import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // The browser calls the Vite server, which forwards /api to the API gateway, so no CORS setup is needed
    proxy: { '/api': process.env.API_URL || 'http://localhost:8090' },
  },
})
