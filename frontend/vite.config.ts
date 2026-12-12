import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // En desarrollo, /api/v1 se reenvía al Spring Boot local. Así el navegador
    // usa el mismo origen y la cookie HttpOnly funciona sin depender de CORS.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
