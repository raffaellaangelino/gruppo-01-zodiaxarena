import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'

// Font in locale: solo il set latino (basta per l'italiano) e solo i pesi usati dai token.
import '@fontsource/cinzel/latin-700.css'
import '@fontsource/cinzel/latin-900.css'
import '@fontsource/cinzel-decorative/latin-900.css'
import '@fontsource/nunito/latin-400.css'
import '@fontsource/nunito/latin-600.css'
import '@fontsource/nunito/latin-700.css'
import '@fontsource/nunito/latin-800.css'

import '@/styles/index.css'
import { App } from '@/app/App'
import { preloadCurrentPage } from '@/app/preloadPages'
import { readToken } from '@/features/auth/tokenStorage'

preloadCurrentPage(window.location.pathname, Boolean(readToken()))

// Un pezzo di pagina che non si carica: dopo un aggiornamento del gioco chi aveva la pagina aperta
// cerca file che non esistono più. Con la rete si ricarica (versione nuova), al massimo una volta
// al minuto, così un errore che si ripete non fa ricaricare all'infinito; senza rete no: c'è la
// schermata «Sei offline» con «Riprova».
window.addEventListener('vite:preloadError', (event) => {
  const last = Number(sessionStorage.getItem('zodiax-chunk-reload') ?? 0)
  if (!navigator.onLine || Date.now() - last < 60_000) return
  event.preventDefault()
  sessionStorage.setItem('zodiax-chunk-reload', String(Date.now()))
  window.location.reload()
})

// PWA: il service worker (public/sw.js) solo nella versione pubblicata; nel server di sviluppo
// la cache dei file confonderebbe il ricaricamento a caldo
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    void navigator.serviceWorker.register('/sw.js')
  })
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
