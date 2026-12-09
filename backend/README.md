# ZodiaxArena · Backend ed Engine

Parte server del gioco, divisa in due servizi Java 21 + Spring Boot:

- **backend** (porta 8081): l'unico servizio con cui parla il frontend
- **engine** (porta 8082): il motore di gioco, isolato, lo chiama solo il backend

## Team Software Developer

| Nome | Cognome | GitHub |
|---|---|---|
| Alessia | Cantelli | [@alessiacantelli](https://github.com/alessiacantelli) |
| Samuele | Querio | [@samueleq-its](https://github.com/samueleq-its) |
| Nicole | Girardi | [@nGirardi3068](https://github.com/nGirardi3068) |

## Stack

| Strumento | Versione | Uso |
|---|---|---|
| Java | 21 | Linguaggio di backend ed engine |
| Spring Boot | 4.1 | Web MVC, Data JPA, Security, Validation, Mail, Actuator |
| MySQL | 9.7 | Database del backend |
| jjwt | 0.12 | Firma e lettura dei JWT |
| springdoc-openapi | 3.0 | Swagger UI e documentazione delle API |
| Lombok | | Meno codice ripetitivo nelle entità e nei DTO |
| JUnit 5 + Spring Boot Test | | Test di backend ed engine |
| Mailpit | 1.27 | SMTP finto per le email in sviluppo |
| Docker Compose | | Avvio di database, engine, backend, Mailpit e frontend |

## Backend

API REST sotto `/api` per tutto quello che il giocatore fa fuori dalla partita: registrazione e accesso, profilo e Fazione, collezione, negozio e pacchetti, mazzi, amici, scambi, sfide e storico delle partite, missioni (compreso il mazzo natale), notifiche. Sotto `/api/backoffice` c'è l'area degli admin per gestire carte, pacchetti, missioni e altri admin.

Il backend conserva tutti i dati su MySQL. Quando serve una regola di gioco (validare un mazzo, calcolare le statistiche delle carte, giocare una sfida) la chiede all'engine e salva il risultato.

- **Autenticazione**: JWT nei cookie `za_access` e `za_refresh` (o header `Authorization: Bearer`); ruolo `ADMIN` per il backoffice
- **Sicurezza delle richieste**: controllo dell'origine contro il CSRF, limite di richieste per IP su controllo nickname e recupero password
- **Email**: recupero password via SMTP; in sviluppo le email finiscono in Mailpit (http://localhost:8025)
- **Documentazione API**: Swagger su http://localhost:8081/swagger-ui/index.html

## Engine

Motore di gioco senza stato: ogni richiesta è indipendente e non salva nulla. Accetta solo chiamate con l'header `X-API-KEY` uguale alla chiave condivisa con il backend (`API_KEY` nel `.env`).

| Endpoint | Cosa fa |
|---|---|
| `POST /api/validate-deck` | Controlla un mazzo secondo il regolamento; un mazzo non valido è un esito (200), non un errore |
| `POST /api/deck-stats` | Calcola ATK e DEF effettivi delle carte nel mazzo (bonus di elemento, Dio, Ascendente, Casa I) |
| `POST /api/play-game` | Gioca una partita completa tra due mazzi e restituisce esito e log di tutti gli eventi |

La partita si gioca tutta in una volta, senza mosse del giocatore: 10 PV a testa, al massimo 30 round, fine per KO, mazzo esaurito o limite di round (poi decidono PV, creature rimaste e difesa residua). Tutto il caso dipende da un seed: con lo stesso seed e gli stessi mazzi la partita è identica, quindi si può rigiocare.

## Flusso di una sfida

1. **Lancio**: il giocatore sfida un avversario scegliendo un proprio mazzo. Il backend fa validare il mazzo all'engine e ne salva una copia, così le modifiche successive al mazzo non cambiano la sfida. Tra due giocatori può esserci una sola sfida in attesa.
2. **Attesa**: l'avversario può accettare o rifiutare, lo sfidante può ritirarla. Se nessuno risponde, dopo 7 giorni la sfida scade.
3. **Accettazione**: l'avversario sceglie il suo mazzo, il backend ne salva una copia e manda le due copie all'engine (`POST /api/play-game`), che gioca tutta la partita.
4. **Esito**: il backend salva esito, seed e log della partita, assegna crediti e progressi delle missioni, e avvisa entrambi i giocatori con una notifica e un evento in tempo reale.

Esito, crediti e missioni si salvano insieme: se qualcosa va storto (anche l'engine che non risponde) non si salva nulla, la sfida resta in attesa e si può accettare di nuovo.

## Scelte di progetto

- **Engine separato e senza stato.** Le regole del gioco stanno in un servizio a parte che non tocca il database: si testano da sole con JUnit e si possono cambiare senza toccare il resto. Solo il backend può chiamarlo, con la chiave `X-API-KEY`.
- **Partite ripetibili con il seed.** Il caso della partita (mescolamento dei mazzi e tiri d'Aria) dipende solo dal seed, che il backend salva con l'esito: con il seed e le copie dei mazzi la partita si può rigiocare identica, per verificarla o per cercare un errore.
- **Niente cancellazioni che rompono lo storico.** Le carte del catalogo si disattivano e i pacchetti si ritirano invece di essere cancellati: collezioni, mazzi, aperture di pacchetti e partite già giocate continuano a puntare a dati che esistono.

## Avvio

Tutto il progetto si avvia con Docker dalla cartella principale del repository:

```bash
cp .env.example .env   # solo la prima volta, poi riempire i valori <...>
docker compose up --build -d
```

Istruzioni complete e variabili d'ambiente in [istruzioni docker.md](<../istruzioni docker.md>); account di prova e contratto del backoffice in [istruzioni backend.md](<../istruzioni backend.md>).

## Profili Spring

Il profilo del backend si sceglie con `SPRING_PROFILES_ACTIVE` nel `.env`.

| Profilo | Effetto |
|---|---|
| `dev` | All'avvio carica anche `data-dev.sql`: account di prova, mazzi e una sfida pronta da accettare (vedi [istruzioni backend.md](<../istruzioni backend.md>)). È il profilo del `.env.example` |
| `securitydisabled` | Apre tutti gli endpoint senza autenticazione e lo segnala nel log. Solo per provare le API in locale, mai in produzione |

Senza profilo il backend carica solo i dati di base (`data.sql`).
Nell'engine la stessa cosa si ottiene con la proprietà `security.enabled=false`, che toglie il controllo della `X-API-KEY`.

## Test

I test JUnit si lanciano dalla cartella di ciascun servizio:

```bash
cd backend && ./mvnw test
cd engine && ./mvnw test
```

## Struttura

```
backend/src/main/java/com/l9_anagrams/
├── auth/          JWT, accesso, CSRF, limite di richieste, primo admin
├── controller/    endpoint REST (giocatore e backoffice)
├── service/       logica applicativa
├── entity/ repo/  modello dati e accesso a MySQL
├── dto/           oggetti scambiati con il frontend
└── integration/engine/  client verso l'engine

engine/src/main/java/com/l9_anagrams/
├── auth/              controllo della X-API-KEY
└── game/
    ├── api/           endpoint REST
    ├── domain/        carte, segni, pianeti, elementi, Dei, Case
    ├── engine/        partita (Game), abilità, statistiche dei mazzi
    └── validation/    regole di composizione del mazzo
```
