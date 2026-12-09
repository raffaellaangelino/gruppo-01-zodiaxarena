# Come è fatto il frontend di Zodiax Arena

Questa cartella spiega **come è costruito** il frontend e **perché**, in modo semplice.

- Come si avvia e quali regole seguire scrivendo codice: [README del frontend](../README.md).
- Perché React e TypeScript: [SCELTE-TECNICHE.md](SCELTE-TECNICHE.md).
- Com'è fatta ogni pagina, su desktop e su telefono: [screenshots/](screenshots/README.md).

**Indice**

1. [In breve](#1-in-breve)
2. [Tecnologie usate](#2-tecnologie-usate)
3. [Come è organizzato il codice](#3-come-è-organizzato-il-codice)
4. [Il viaggio di una pagina: dall'indirizzo ai dati](#4-il-viaggio-di-una-pagina-dallindirizzo-ai-dati)
5. [Desktop e telefono](#5-desktop-e-telefono)
6. [Prestazioni](#6-prestazioni)
7. [App installabile (PWA) e assenza di rete](#7-app-installabile-pwa-e-assenza-di-rete)
8. [SEO: farsi trovare dai motori di ricerca](#8-seo-farsi-trovare-dai-motori-di-ricerca)
9. [Design system e accessibilità](#9-design-system-e-accessibilità)
10. [Come controlliamo la qualità](#10-come-controlliamo-la-qualità)
11. [Parole che ricorrono](#11-parole-che-ricorrono)

---

## 1. In breve

Il frontend è una **single page application**: il browser scarica una volta l'applicazione e poi
cambia pagina senza ricaricare. Tutti i dati arrivano dal backend Spring attraverso le API REST sotto
`/api`. Il frontend non decide mai le regole del gioco: le partite le gioca il server, noi le
mostriamo (il Rotolo e il Verdetto).

Tre idee guidano tutto il progetto:

- **Sembra un gioco, non un sito.** Lo stesso linguaggio visivo ovunque: cielo, costellazioni, oro
  delle carte. Ogni componente nasce da lì.
- **Il giocatore non aspetta.** I dati essenziali arrivano prima di mostrare la pagina, le pagine si
  scaricano a pezzi e in anticipo, le immagini importanti hanno la precedenza.
- **Funziona bene anche sul telefono.** Non è il desktop rimpicciolito: menu in basso, fogli che
  salgono dal basso, aree di tocco grandi almeno 44 px.

## 2. Tecnologie usate

| Tecnologia                 | A cosa serve                                           | Perché questa                                                                   |
| -------------------------- | ------------------------------------------------------ | ------------------------------------------------------------------------------- |
| **React 19**               | Disegna l'interfaccia a componenti                     | Il più diffuso; la versione 19 gestisce da sola `<title>` e `<meta>` per pagina |
| **TypeScript**             | JavaScript con i tipi                                  | Gli errori (un campo sbagliato del backend) si vedono prima di aprire il gioco  |
| **Vite 8**                 | Server di sviluppo e build                             | Avvio istantaneo, divide da solo il codice in pezzi                             |
| **Tailwind CSS 4**         | Stili con classi (`p-4`, `text-gold`)                  | Collegato ai nostri token: si usano solo colori e misure del design system      |
| **React Router 7**         | Gli indirizzi delle pagine (`/collezione`, `/sfide`)   | Lo standard per React                                                           |
| **TanStack Query 5**       | Scarica i dati dal server e li tiene in memoria        | Cache, nuovi tentativi ed errori senza scriverli a mano in ogni pagina          |
| **oxlint**                 | Controllo del codice, anche accessibilità              | Molto veloce; si ferma anche sui soli avvisi                                    |
| **Prettier**               | Formattazione e ordine delle classi Tailwind           | Tutti scriviamo il codice nello stesso modo                                     |
| **@fontsource**            | Font Cinzel e Nunito dentro il progetto                | Niente chiamate a Google Fonts: più veloce e più rispettoso della privacy       |
| **nginx** (nel Dockerfile) | Serve i file della build e inoltra `/api` al backend   | Leggero; imposta anche la cache dei file e le intestazioni di sicurezza         |
| **Service worker**         | Rende il gioco installabile e lo apre anche senza rete | Scritto a mano (`public/sw.js`, circa 80 righe), senza librerie                 |

Non usiamo librerie di componenti già pronte (niente Material UI, Bootstrap e simili): pulsanti,
pannelli, finestre e carte sono nostri, perché devono avere l'aspetto del gioco.

## 3. Come è organizzato il codice

Il codice è diviso **per funzione del gioco**, non per tipo di file. Tutto quello che riguarda la
collezione sta in `features/collection/`: pagine, componenti, chiamate API, testi.

```
src/
├── app/          avvio, mappa delle pagine, barre del gioco, SEO, precaricamento
├── features/     una cartella per funzione del gioco
│   ├── auth/  registration/  onboarding/      accesso, registrazione, scelta del Dio
│   ├── home/  landing/  guide/  legal/        Home, landing, Guida e regolamento, privacy
│   ├── cards/  collection/  decks/  shop/     catalogo, Collezione, Cielo (mazzo), Negozio
│   ├── challenges/  matches/  trades/         Sfide, partite (Rotolo e Verdetto), Scambi
│   ├── missions/  friends/  player/  players/ Missioni, Amici, Profilo, profili degli altri
│   ├── notifications/  live/  settings/       notifiche, eventi in tempo reale, Impostazioni
│   └── backoffice/                            pagine dell'amministratore (/admin)
├── components/   pezzi riusabili che non conoscono il gioco (pulsanti, pannelli, finestre…)
├── hooks/        comportamenti riusabili (es. "chiudi con Esc o tocco fuori")
├── lib/          funzioni senza React (chiamate HTTP, date, plurali)
├── domain/       tipi e nomi del gioco (segni, elementi, rarità, Dei)
├── config/       variabili d'ambiente e breakpoint
├── mocks/        dati di esempio per lavorare senza backend
├── assets/       immagini in WebP, carte, icone
└── styles/       token del design system e tema Tailwind
```

Dentro ogni funzione i file hanno sempre lo stesso ruolo:

| File          | Contiene                                                            |
| ------------- | ------------------------------------------------------------------- |
| `api.ts`      | Le chiamate al backend (solo qui si scrive un indirizzo `/api/...`) |
| `dto.ts`      | Il "traduttore" dalle risposte del backend ai tipi del frontend     |
| `queries.ts`  | Come si leggono i dati e per quanto restano in memoria              |
| `messages.ts` | I testi mostrati al giocatore (un posto solo, facile da correggere) |
| `pages/`      | Le pagine collegate a un indirizzo                                  |
| `components/` | I pezzi usati solo da questa funzione                               |

**Regola d'oro:** se una cosa serve in più posti, ha un suo file e si importa. Per esempio i colori
delle rarità stanno solo in `components/game/tierStyle.ts`, e la chiusura dei pannelli con Esc o
tocco fuori solo in `hooks/useDismiss.ts`.

## 4. Il viaggio di una pagina: dall'indirizzo ai dati

Cosa succede quando un giocatore apre, per esempio, `/collezione`:

1. **L'indirizzo sceglie la pagina** (`app/AppRoutes.tsx`). Le pagine riservate sono dentro
   `RequireAuth`: senza accesso si finisce su "Accedi", e dopo l'accesso si torna alla pagina chiesta.
2. **I dati essenziali arrivano prima** (`app/boot/BootGate.tsx`). Riepilogo del giocatore e Home si
   scaricano insieme, in parallelo; il catalogo delle carte parte nello stesso momento ma non fa
   aspettare. Se ci mettono più di 150 ms compare la schermata di caricamento con la costellazione,
   mai per meno di 400 ms (niente lampi).
3. **La pagina chiede i suoi dati** con un hook (`useCollection()` in `features/collection/queries.ts`).
   TanStack Query li scarica, li tiene in memoria e li ridà subito se si torna sulla pagina. Restano
   "freschi" 30 secondi (`app/queryClient.ts`).
4. **Il traduttore sistema le risposte** (`dto.ts`). Se il backend rinomina un campo, si corregge in
   un punto solo.
5. **Gli aggiornamenti arrivano da soli** (`features/live/`). Il backend manda eventi in tempo reale
   (una sfida ricevuta, una partita finita) e il frontend aggiorna solo i dati interessati. Se la
   connessione cade, si ricollega aspettando sempre di più (1 s, 2 s, 5 s… fino a 30 s).

Se qualcosa va storto:

- un errore della pagina mostra un messaggio con "Riprova" al posto della pagina, ma le barre del
  gioco restano (`app/PageErrorBoundary.tsx`);
- un errore 4xx non si riprova (non cambierebbe nulla), un errore di rete o 5xx si riprova una volta.

## 5. Desktop e telefono

Una sola applicazione, due impaginazioni. Il confine principale è a **1280 px** (`xl`):

|                   | Desktop (da 1280 px)                                 | Telefono e tablet                                         |
| ----------------- | ---------------------------------------------------- | --------------------------------------------------------- |
| Navigazione       | Barra di gioco in alto                               | Intestazione in alto e barra con 5 sezioni in basso       |
| Pagina            | **Ferma**: scorrono solo i pannelli con liste lunghe | Scorre la pagina intera (niente scroll dentro i pannelli) |
| Dettagli          | Pannelli affiancati o finestre al centro             | **Fogli che salgono dal basso** (bottom sheet)            |
| Filtri Collezione | Barra dei filtri sempre visibile                     | Barra compatta fissa, i filtri si aprono in un foglio     |

Come si sceglie:

- se cambia **solo lo stile**, si usano i prefissi di Tailwind (`p-4 xl:p-8`);
- se cambiano **i contenuti** (componenti diversi, testi più corti), si usa
  `useMediaQuery(MEDIA.desktop)`. Le media query stanno in `config/breakpoints.ts`.

Accorgimenti per il telefono che si ritrovano in tutto il gioco:

- **Aree di tocco di almeno 44 × 44 px.** Quando il disegno è più piccolo, la classe `hit-area`
  allarga la zona toccabile senza cambiare l'aspetto.
- **Testi mai sotto i 12 px.**
- **Barre che si nascondono scorrendo** e ricompaiono appena si torna su (`hooks/useHideOnScroll.ts`).
- **Finestre e fogli bloccano lo scorrimento** della pagina dietro (`components/overlay/Dialog.tsx`).
- **Notch e barra di sistema rispettati** con le classi `pt-safe` e `pb-safe`.
- **Partita solo in verticale**: in orizzontale un avviso chiede di girare il telefono
  (`components/layout/RotateNotice.tsx`).
- **Liste lunghe disegnate a pezzi**: le prime righe subito, le altre mentre si scorre
  (`hooks/useProgressiveList.ts`, `hooks/useLoadMore.ts`).

## 6. Prestazioni

Le abbiamo misurate simulando un telefono di fascia media: processore 4 volte più lento e rete da
1,6 Mbps con 150 ms di latenza. Le metriche sono quelle di Google (Core Web Vitals):

- **FCP**: quando compare il primo contenuto;
- **LCP**: quando compare l'elemento principale, per esempio la key art;
- **TBT**: quanto tempo il telefono resta bloccato e non risponde ai tocchi;
- **CLS**: quanto la pagina "salta" mentre si carica (0 = per niente).

| Pagina     | Prima                              | Dopo                               |
| ---------- | ---------------------------------- | ---------------------------------- |
| Landing    | FCP 2,6 s · LCP 3,7 s · TBT 525 ms | FCP 1,6 s · LCP 3,0 s · TBT 108 ms |
| Accedi     | FCP 2,0 s · LCP 3,0 s              | FCP 1,5 s · LCP 2,5 s              |
| Home       | LCP 3,2 s                          | LCP 2,5 s                          |
| Collezione | LCP 4,7 s · CLS 0,14               | LCP 3,7 s · CLS 0                  |
| Negozio    | LCP 4,6 s                          | LCP 3,4 s                          |

Il JavaScript scaricato all'apertura è passato da **260 KB a 125 KB** compressi.

Cosa abbiamo fatto, in parole semplici:

1. **Ogni pagina è un pezzo separato** (code splitting). In `AppRoutes.tsx` le pagine si caricano con
   `lazy(() => import(...))`, così chi apre la landing non scarica il backoffice. Restano subito
   pronte solo le pagine d'ingresso: landing, Home, Accedi e 404.
2. **Il pezzo della pagina aperta parte subito**, in parallelo ai dati, invece di aspettarli
   (`app/preloadPages.ts`).
3. **Le sezioni principali si scaricano in anticipo**, 4 secondi dopo l'apertura e solo per chi ha
   fatto l'accesso. Così passare da Collezione a Negozio è immediato. Non succede se il telefono è in
   risparmio dati o su rete 2G/3G.
4. **Le immagini importanti hanno la precedenza.** Le prime carte della Collezione e il pacchetto in
   primo piano usano `fetchPriority="high"`; le altre si caricano solo quando servono.
5. **Niente salti della pagina.** Le immagini hanno le proporzioni dichiarate (`aspect-[480/744]`) e
   i titoli non vanno più a capo quando arriva il font: CLS da 0,14 a 0.
6. **Immagini in WebP e font ridotti.** Dei font carichiamo solo l'alfabeto latino e solo i pesi
   usati.
7. **Cache lunga dei file.** I file in `/assets/` hanno un codice nel nome che cambia a ogni build,
   quindi nginx li fa tenere in cache per un anno; `index.html` invece si ricontrolla sempre.
8. **Aggiornamenti senza pagine rotte.** Se dopo un aggiornamento manca un pezzo di pagina, la pagina
   si ricarica da sola con la versione nuova, al massimo una volta al minuto (`main.tsx`).

La partita (il Rotolo) ha un LCP di circa 4,3 s perché è un'animazione: la scena entra apposta un
po' alla volta. Non è un caricamento lento.

## 7. App installabile (PWA) e assenza di rete

Dal telefono si può **aggiungere alla schermata Home**: il gioco si apre a schermo intero, in
verticale, con la sua icona, come un'app. I file coinvolti:

| File                                  | Ruolo                                                        |
| ------------------------------------- | ------------------------------------------------------------ |
| `public/manifest.webmanifest`         | Nome, icone, colori, schermo intero e orientamento verticale |
| `public/sw.js`                        | Il service worker: decide cosa prendere dalla cache          |
| `public/offline.html`                 | Pagina di riserva se il gioco non è mai stato aperto         |
| `components/layout/OfflineNotice.tsx` | Avviso "Sei offline" nello stile del gioco, con "Riprova"    |

Il service worker è **prudente di proposito**, perché il gioco vive sul server:

- **`/api` non passa mai dalla cache**: niente dati vecchi, niente dati di un altro giocatore;
- **i file in `/assets/`** si prendono dalla cache se ci sono (non cambiano mai);
- **le pagine arrivano sempre dalla rete**, così un aggiornamento si vede subito. Senza rete si apre
  l'ultima versione salvata e compare l'avviso "Sei offline".

Il service worker è attivo solo nella build pubblicata, non con `npm run dev`. Per cambiare il suo
comportamento si alza `VERSION` in `sw.js`: le cache vecchie si cancellano da sole.

## 8. SEO: farsi trovare dai motori di ricerca

Solo 5 pagine sono pubbliche e vanno trovate: landing (`/`), regolamento, registrazione, accesso e
privacy. Tutto il resto è personale e va tenuto fuori dai risultati.

| Cosa                   | Dove                                    | A cosa serve                                                                 |
| ---------------------- | --------------------------------------- | ---------------------------------------------------------------------------- |
| Titolo per pagina      | `<title>` in ogni pagina                | Il titolo nella scheda del browser e nei risultati di ricerca                |
| Descrizione per pagina | `app/pageDescriptions.ts` + `PageMeta`  | Il testo sotto il titolo nei risultati di Google                             |
| Indirizzo canonico     | `CanonicalUrl` in `app/seo.tsx`         | Dice a Google qual è l'indirizzo "vero", senza `?filtri` e `#capitoli`       |
| `noindex`              | `PageMeta noindex`                      | Tiene fuori pagine del gioco, recupero password e 404                        |
| Anteprima nei social   | Open Graph e Twitter in `index.html`    | Titolo, testo e immagine quando si condivide il link (WhatsApp, Telegram…)   |
| Immagine di anteprima  | `public/og-image.jpg` (1200 × 630)      | Il logo davanti al trono vuoto, dalla key art del gioco                      |
| Dati strutturati       | JSON-LD in `index.html`                 | Dice a Google che è un videogioco gratuito, in italiano, da browser          |
| `robots.txt`           | Generato dalla build (`vite.config.ts`) | Chiede ai motori di non entrare nelle sezioni private (calcolate da `PATHS`) |
| `sitemap.xml`          | Generata dalla build se c'è `SITE_URL`  | L'elenco delle 5 pagine pubbliche                                            |

**Come funziona `PageMeta`.** I meta di partenza sono scritti in `index.html`, così li leggono anche i
servizi che non eseguono JavaScript, come le anteprime dei social. Quando si apre una pagina,
`PageMeta` cambia la descrizione o aggiunge `noindex`; quando si esce, rimette tutto com'era. Uso:

```tsx
<title>Accedi · Zodiax Arena</title>
<PageMeta description={PAGE_DESCRIPTIONS.login} />
```

**Il dominio.** Sitemap e immagine di anteprima vogliono l'indirizzo completo del sito, che oggi
non abbiamo. Quando ci sarà, basta passarlo alla build:

```bash
SITE_URL=https://indirizzo-del-gioco npm run build
# oppure con Docker
docker compose build --build-arg SITE_URL=https://indirizzo-del-gioco frontend
```

Senza `SITE_URL` funziona tutto tranne la sitemap, che non viene creata: non inventiamo un dominio.

**Limiti noti e prossimi passi.** Essendo un'app in JavaScript, i motori che non lo eseguono vedono
solo i meta di `index.html`. Google lo esegue, molti altri no. I due miglioramenti con più effetto:

- generare in build l'HTML statico delle 5 pagine pubbliche (prerendering);
- dare a ogni capitolo del regolamento un indirizzo suo (oggi è `#capitolo`, e Google lo considera
  una pagina sola).

## 9. Design system e accessibilità

Il design system è la "cassetta degli attrezzi" visiva: colori, font, misure, componenti.

- **I valori stanno in un posto solo**: `styles/tokens.css` (variabili `--za-*`). È una copia del
  design system del progetto: si cambia là e poi si ricopia.
- **Tailwind usa solo quei valori.** `text-blue-500` o `shadow-lg` non producono niente, apposta: se
  manca un colore, si aggiunge al design system.
- **Una classe per livello di testo** (`type-h1`, `type-body`, `type-label`…) imposta insieme font,
  misura, interlinea e spaziatura.
- **I componenti principali** (in `components/`):

| Componente                                        | Cos'è                                                      |
| ------------------------------------------------- | ---------------------------------------------------------- |
| `GoldButton`, `SecondaryButton`, `TertiaryButton` | I tre livelli di pulsante, con la cornice disegnata in SVG |
| `TilePanel`, `BandPanel`, `ScrollPanel`           | I pannelli a incavo con il filo d'oro                      |
| `Dialog`                                          | Finestra al centro o foglio dal basso (`sheet`)            |
| `GameCard`                                        | La carta in tutte le misure, con l'alone della rarità      |
| `Icon`                                            | Le icone del gioco da un unico sprite SVG                  |
| `LoadingConstellation`                            | Il caricamento: una costellazione che si accende           |

**Accessibilità**, controllata dal lint e a mano:

- focus sempre visibile quando si usa la tastiera;
- contrasto dei colori verificato sui token;
- mai il solo colore per dare un'informazione (la rarità ha anche il nome);
- pannelli che si chiudono con Esc e restituiscono il fuoco al pulsante che li ha aperti;
- `aria-label` sui pulsanti fatti solo di icone;
- testi in rem, così seguono la grandezza del carattere scelta nel browser.

## 10. Come controlliamo la qualità

Prima di ogni commit:

```bash
npm run format   # formatta il codice
npm run lint     # controllo del codice (si ferma anche sugli avvisi)
npm run build    # controllo dei tipi + build
```

Poi lo proviamo davvero nel browser: script automatici (Playwright) aprono il gioco con un account
di test e **misurano**, invece di guardare a occhio:

- nessuna pagina più larga dello schermo, a 330 e 390 px (28 pagine);
- su desktop le pagine stanno nello schermo senza scorrere, a 1280 e 1440 px;
- i pannelli restano dentro i margini e nessun contenuto esce dal suo contenitore;
- aree di tocco di almeno 44 px;
- nessun errore in console e nessuna risposta del server ≥ 400;
- prestazioni con telefono e rete simulati (sezione 6).

Pulizia del codice (dicembre 2026), con script nostri:

- tolti un componente e un'immagine mai usati e 29 testi che nessuna pagina mostrava più;
- unite le parti ripetute in un posto solo (colori delle rarità, chiusura dei pannelli).

## 11. Parole che ricorrono

| Parola                 | Significato                                                                     |
| ---------------------- | ------------------------------------------------------------------------------- |
| **Build**              | La versione "impacchettata" del gioco che va online (`npm run build` → `dist/`) |
| **Bundle / pezzo**     | Un file JavaScript prodotto dalla build; il gioco è diviso in molti pezzi       |
| **Cache**              | Copia salvata di un dato o di un file, per non riscaricarlo                     |
| **Hook**               | Funzione di React che dà a un componente un comportamento (`useDismiss`)        |
| **Breakpoint**         | La larghezza dello schermo a cui cambia l'impaginazione (768, 1280 px…)         |
| **Bottom sheet**       | Pannello che sale dal basso sul telefono, al posto di una finestra al centro    |
| **Token**              | Un valore del design system con un nome (`--za-gold` = l'oro delle carte)       |
| **DTO**                | La forma dei dati come la manda il backend, prima della traduzione              |
| **Service worker**     | Script del browser che sta tra il gioco e la rete; serve per la PWA             |
| **PWA**                | Sito installabile come un'app (Progressive Web App)                             |
| **Canonico**           | L'indirizzo ufficiale di una pagina, per i motori di ricerca                    |
| **Open Graph**         | I meta che decidono l'anteprima di un link nei social                           |
| **LCP, FCP, CLS, TBT** | Le misure di velocità di Google (sezione 6)                                     |
