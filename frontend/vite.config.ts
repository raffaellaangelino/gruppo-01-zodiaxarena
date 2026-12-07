import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, type Plugin, type ProxyOptions } from 'vite'
import { PATHS } from './src/app/paths.ts'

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

/**
 * Indirizzo pubblico del sito (es. `https://zodiax.example`), senza `/` finale. Facoltativo: con
 * lui le anteprime dei social ricevono l'immagine con l'indirizzo intero e la build scrive la
 * sitemap; senza, i meta restano relativi e la sitemap non c'è (non si inventa un dominio).
 */
const siteUrl = (process.env.SITE_URL ?? '').replace(/\/+$/, '')

/** Pagine aperte a tutti, da far trovare ai motori di ricerca. */
const PUBLIC_PAGES: string[] = [PATHS.home, PATHS.rules, PATHS.register, PATHS.login, PATHS.privacy]

/**
 * SEO della build: completa `%SITE_URL%` in `index.html` e scrive `robots.txt` (le pagine del
 * gioco e del backoffice sono personali: fuori dalla scansione) e, se c'è l'indirizzo, la sitemap.
 */
function seo(): Plugin {
  const privatePrefixes = [
    ...new Set(
      Object.values(PATHS)
        .filter((path) => !PUBLIC_PAGES.includes(path))
        .map((path) => '/' + path.split('/')[1]),
    ),
  ].filter((prefix) => prefix !== '/')
  return {
    name: 'zodiax-seo',
    transformIndexHtml: { order: 'pre', handler: (html) => html.replaceAll('%SITE_URL%', siteUrl) },
    generateBundle() {
      const robots = [
        'User-agent: *',
        ...privatePrefixes.sort().map((prefix) => `Disallow: ${prefix}`),
        ...(siteUrl ? ['', `Sitemap: ${siteUrl}/sitemap.xml`] : []),
      ]
      this.emitFile({ type: 'asset', fileName: 'robots.txt', source: robots.join('\n') + '\n' })
      if (!siteUrl) return
      const today = new Date().toISOString().slice(0, 10)
      const urls = PUBLIC_PAGES.map(
        (path) => `  <url><loc>${siteUrl}${path}</loc><lastmod>${today}</lastmod></url>`,
      )
      const sitemap = [
        '<?xml version="1.0" encoding="UTF-8"?>',
        '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">',
        ...urls,
        '</urlset>',
      ]
      this.emitFile({ type: 'asset', fileName: 'sitemap.xml', source: sitemap.join('\n') + '\n' })
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss(), seo()],
  // Alias @/ → src/, letti da tsconfig.app.json
  resolve: { tsconfigPaths: true },
  server: { proxy },
  preview: { proxy },
})
