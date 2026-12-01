import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, type ProxyOptions } from 'vite'

/**
 * Indirizzo del backend Spring a cui il server di sviluppo inoltra le chiamate `/api`.
 * Si cambia con la variabile d'ambiente `API_TARGET`; nel container lo fa nginx.
 */
const apiTarget = process.env.API_TARGET ?? 'http://localhost:8081'

/**
 * Inoltro di `/api` al backend: uguale per il server di sviluppo e per `npm run preview`.
 * Se il backend chiude una risposta a metà (riavvio durante uno stream di eventi), il proxy
 * chiude anche quella verso il browser: altrimenti la pagina resterebbe in ascolto di una
 * connessione morta e non si ricollegherebbe. nginx lo fa già da solo.
 */
const proxy: Record<string, ProxyOptions> = {
  '/api': {
    target: apiTarget,
    changeOrigin: true,
    configure: (server) =>
      server.on('proxyRes', (proxyRes, _req, res) =>
        proxyRes.on('close', () => {
          if (!res.writableEnded) res.destroy()
        }),
      ),
  },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  // Alias @/ → src/, letti da tsconfig.app.json
  resolve: { tsconfigPaths: true },
  server: { proxy },
  preview: { proxy },
})
