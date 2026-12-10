import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, type Plugin, type ProxyOptions } from 'vite'
import { PAGE_DESCRIPTIONS, PUBLIC_PAGE_META } from './src/app/pageDescriptions.ts'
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

const escapeMarkup = (value: string) =>
  value
    .replaceAll('&', '&amp;')
    .replaceAll('"', '&quot;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')

/** Metadati pubblici disponibili anche per i crawler che non eseguono JavaScript. */
function seo(): Plugin {
  let isBuild = false
  const pageHtml = (html: string, page?: (typeof PUBLIC_PAGE_META)[number]) => {
    const title = escapeMarkup(page?.title ?? 'Zodiax Arena')
    const description = escapeMarkup(page?.description ?? PAGE_DESCRIPTIONS.landing)
    const address = escapeMarkup(siteUrl + (page?.path ?? ''))
    const canonical =
      siteUrl && page
        ? `<link rel="canonical" href="${address}" />
    <meta property="og:url" content="${address}" />`
        : ''
    return html
      .replaceAll('%SITE_URL%', escapeMarkup(siteUrl))
      .replaceAll('%PAGE_TITLE%', title)
      .replaceAll('%PAGE_DESCRIPTION%', description)
      .replace('<!-- canonical -->', canonical)
      .replace('<!-- landing-start -->', '')
      .replace('<!-- landing-end -->', '')
  }

  return {
    name: 'zodiax-seo',
    configResolved(config) {
      isBuild = config.command === 'build'
    },
    transformIndexHtml: {
      order: 'pre',
      handler(html, context) {
        if (isBuild) return html
        return pageHtml(
          html,
          PUBLIC_PAGE_META.find(({ path }) => path === context.path) ?? PUBLIC_PAGE_META[0],
        )
      },
    },
    generateBundle: {
      order: 'post',
      handler(_options, bundle) {
        const index = bundle['index.html']
        if (index?.type !== 'asset' || typeof index.source !== 'string') {
          this.error('index.html mancante nella build del frontend')
        }
        const template = index.source
        const secondaryTemplate = template.replace(
          /<!-- landing-start -->[\s\S]*?<!-- landing-end -->/,
          '',
        )
        index.source = pageHtml(template, PUBLIC_PAGE_META[0])
        this.emitFile({
          type: 'asset',
          fileName: '__app.html',
          source: pageHtml(secondaryTemplate),
        })
        for (const page of PUBLIC_PAGE_META.slice(1)) {
          this.emitFile({
            type: 'asset',
            fileName: `${page.path.slice(1)}/index.html`,
            source: pageHtml(secondaryTemplate, page),
          })
        }

        // Mantiene gli URL dinamici di React e distingue un percorso inesistente da una pagina.
        const routes = Object.values(PATHS)
          .filter((path) => path !== PATHS.home)
          .map((path) => path.replace(/:[^/]+/g, '[^/]+'))
        this.emitFile({
          type: 'asset',
          fileName: 'spa-routes.conf',
          source:
            [
              'map $uri $zodiax_spa_route {',
              '    default 0;',
              ...routes.map((path) => `    ~*^${path}/?$ 1;`),
              '}',
            ].join('\n') + '\n',
        })

        const robots = [
          'User-agent: *',
          'Disallow: /api/',
          ...(siteUrl ? ['', `Sitemap: ${siteUrl}/sitemap.xml`] : []),
        ]
        this.emitFile({ type: 'asset', fileName: 'robots.txt', source: robots.join('\n') + '\n' })
        if (!siteUrl) return

        const urls = PUBLIC_PAGE_META.map(
          ({ path }) => `  <url><loc>${escapeMarkup(siteUrl + path)}</loc></url>`,
        )
        const sitemap = [
          '<?xml version="1.0" encoding="UTF-8"?>',
          '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">',
          ...urls,
          '</urlset>',
          '',
        ]
        this.emitFile({ type: 'asset', fileName: 'sitemap.xml', source: sitemap.join('\n') })
      },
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
