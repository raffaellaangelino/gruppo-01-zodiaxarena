# ZodiaxArena · Gruppo 01 · L9

ITS ICT Piemonte · Laboratorio Integrato 2026 · **Gruppo 01 · Team L9**

## Il gioco

Zodiax Arena è un gioco di carte collezionabili online ispirato all’astrologia e alla mitologia greca. Ogni giocatore sceglie una Fazione divina e compone il proprio **Cielo** con sette creature, una per pianeta, e un Ascendente. Quando un avversario accetta la sfida, il motore risolve la partita automaticamente e il **Rotolo di Lachesi** permette di rivederla round per round. La collezione cresce aprendo pacchetti e scambiando carte con gli amici.

Le regole di composizione del mazzo e di combattimento sono nel [regolamento](docs/prototipo/regolamento.html).

## Tecnologie utilizzate

- **Frontend web** — React, TypeScript, Vite, Tailwind CSS e TanStack Query.
- **Backend e motore di gioco** — Java 21, Spring Boot e Maven. Il frontend comunica con il backend tramite API REST documentate con OpenAPI e Swagger UI.
- **Database e servizi locali** — MySQL per la persistenza, Docker Compose per l’avvio dei servizi, Nginx per servire il frontend e inoltrare le richieste API, Mailpit per le email di sviluppo.
- **Test e verifiche** — JUnit per backend e motore, Lighthouse per le verifiche di SEO e prestazioni del sito.

## Struttura del repository

- `frontend/`, `backend/` ed `engine/` contengono l'applicazione e il motore di gioco.
- [docs/istruzioni](docs/istruzioni/) raccoglie le guide per [Docker](<docs/istruzioni/istruzioni docker.md>), [backend](<docs/istruzioni/istruzioni backend.md>) e [frontend](<docs/istruzioni/istruzioni frontend.md>).
- [docs/prototipo](docs/prototipo/) contiene la [landing originale](docs/prototipo/index.html), il [regolamento HTML](docs/prototipo/regolamento.html) e le relative immagini.
- [docs/materiali](docs/materiali/) raccoglie il budget, le presentazioni e il PDF del progetto.

I comandi Docker Compose si eseguono dalla root, dove si trovano `docker-compose.yaml` e `.env.example`.

## Team

| Nome | Corso | GitHub |
|---|---|---|
| Raffaella Pia Angelino (Team Leader) | Digital Strategist | @raffaellaangelino |
| Giordano Zorzi | Digital Strategist | @giordanozorzi-byte |
| Alessandro Lazzaro | Digital Strategist | @alessandrolazzaro-sudo |
| Alessia Cantelli | Software Developer | @alessiacantelli |
| Samuele Querio | Software Developer | @samueleq-its |
| Nicole Girardi | Software Developer | @nGirardi3068 |
| Alex Pulerà | Web Developer | @alexpulera-stack |
| Luca Varesio | Web Developer | @lucavaresio |
| Micheal Alibrando | Web Developer | @micheal-alibrando |

### Compiti per area

- **Sviluppo web** — Luca Varesio, Alex Pulerà e Micheal Alibrando hanno sviluppato il frontend e l’interfaccia dell’applicazione e svolto i test SEO del sito.
- **Sviluppo software** — Samuele Querio, Nicole Girardi e Alessia Cantelli hanno sviluppato il backend, il database e il motore di gioco.
- **Strategia digitale** — Raffaella Pia Angelino, Giordano Zorzi e Alessandro Lazzaro si sono occupati dell’ideazione del gioco e del suo aspetto grafico, dell’analisi di mercato, del marketing e della strategia digitale per promuovere il gioco.

## Milestone

| Milestone | Data |
|---|---|
| M0 · Setup | 23/10/2026 |
| M1 · Primo incontro col cliente | 02/11/2026 |
| M2 · SAL | 23/11/2026 |
| M3 · Presentazione finale | 10/12/2026 |
