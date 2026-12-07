/*
 * Service worker di Zodiax Arena (PWA): rende il gioco installabile e senza rete apre il gioco
 * dalla cache, invece dell'errore del browser. Volutamente prudente, perché il gioco vive sul server:
 * - /api: mai toccato (niente dati vecchi, niente risposte di un altro giocatore);
 * - /assets/: file con l'hash nel nome, non cambiano mai → dalla cache se ci sono;
 * - pagine: sempre dalla rete (così un aggiornamento arriva subito); senza rete l'ultima
 *   index.html conservata, e l'app mostra la sua schermata «Sei offline» (OfflineNotice);
 *   offline.html solo se il gioco non è mai stato aperto su questo dispositivo.
 * Per cambiare il comportamento si alza VERSION: le cache vecchie si cancellano all'attivazione.
 */
const VERSION = 'v1'
const STATIC = `zodiax-static-${VERSION}`
const OFFLINE = ['/offline.html', '/icon-192.png']
/** La chiave sotto cui si conserva l'ultima index.html ricevuta (vale per ogni percorso). */
const SHELL = '/__shell'

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(STATIC)
      .then((cache) => cache.addAll(OFFLINE))
      .then(() => self.skipWaiting()),
  )
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys.filter((k) => k.startsWith('zodiax-') && k !== STATIC).map((k) => caches.delete(k)),
        ),
      )
      .then(() => self.clients.claim()),
  )
})

self.addEventListener('fetch', (event) => {
  const { request } = event
  if (request.method !== 'GET') return
  const url = new URL(request.url)
  if (url.origin !== self.location.origin || url.pathname.startsWith('/api/')) return

  // Pagine: sempre dalla rete; la risposta buona si conserva come «shell» dell'app (è sempre
  // index.html), così senza rete il gioco si apre dalla cache e mostra la sua schermata offline.
  // offline.html solo se il gioco non è mai stato aperto qui.
  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response.ok && response.headers.get('content-type')?.includes('text/html')) {
            const copy = response.clone()
            void caches.open(STATIC).then((cache) => cache.put(SHELL, copy))
          }
          return response
        })
        .catch(() => caches.match(SHELL).then((shell) => shell ?? caches.match('/offline.html'))),
    )
    return
  }

  // I file della pagina offline (l'icona) arrivano dalla cache anche senza rete
  if (OFFLINE.includes(url.pathname)) {
    event.respondWith(caches.match(request).then((hit) => hit ?? fetch(request)))
    return
  }

  if (url.pathname.startsWith('/assets/')) {
    event.respondWith(
      caches.open(STATIC).then((cache) =>
        cache.match(request).then(
          (hit) =>
            hit ??
            fetch(request).then((response) => {
              if (response.ok) cache.put(request, response.clone())
              return response
            }),
        ),
      ),
    )
  }
})
