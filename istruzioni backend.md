porta 8081

## documentazione API  
http://localhost:8081/swagger-ui/index.html

## email di sviluppo (Mailpit)
http://localhost:8025 · qui arrivano le email di recupero password (nessuna email esce davvero). Variabili in `istruzioni docker.md`



## Account di prova per il SAL

Creati da `backend/src/main/resources/data-dev.sql` (solo con il profilo `dev`, quello del docker compose) a ogni avvio, se non esistono già.

| Giocatore | Email (login) | Password | Segno | Fazione | Crediti |
|---|---|---|---|---|---|
| **Vega** | `vega@zodiax.test` | `Vega2026sal` | Leone | EFESTO (Fuoco) | 450 |
| **Antares** | `antares@zodiax.test` | `Antares2026sal` | Scorpione | POSEIDONE (Acqua) | 380 |

Entrambi hanno già completato i primi passi (Fazione scelta).

**Mazzi** (2 per giocatore, tutti validi: 7 creature una per pianeta, da 1 a 3 per elemento, più l'Ascendente)

| Giocatore | Mazzo | Ascendente | Elementi |
|---|---|---|---|
| Vega | Cielo di Fuoco | Leone | Fuoco 2 · Terra 2 · Aria 2 · Acqua 1 |
| Vega | Marea d'Agosto | Ariete | Fuoco 2 · Acqua 2 · Terra 2 · Aria 1 |
| Antares | Abisso | Scorpione | Acqua 2 · Terra 2 · Aria 2 · Fuoco 1 |
| Antares | Terra e Vento | Toro | Acqua 2 · Terra 2 · Fuoco 2 · Aria 1 |

Oltre alle carte dei mazzi, ognuno ha 5 carte in più (con un doppione: Vega Marte-Ariete, Antares Luna-Cancro).

**Sfida pronta da accettare**: Vega ha sfidato Antares con il mazzo "Cielo di Fuoco".
Per giocarla: accedere come **Antares** → Sfide → Da giocare → Accetta, scegliendo uno dei suoi mazzi.

La sfida si crea una sola volta: dopo averla giocata non si ricrea al riavvio.
Per ripartire da zero: `docker compose down -v` e poi `docker compose up -d` (cancella tutto il database locale).

L'account di test precedente (`mail@example.com`) è stato rimosso.

## Contratto Backoffice

Gli endpoint sotto `/api/backoffice/**` richiedono autenticazione JWT con ruolo `ADMIN`.
Chi non è admin riceve **404** (lo stesso di un percorso inesistente), così l'area non si rivela; chi non è autenticato riceve 401.
Login, register e refresh rispondono con il campo `"admin": true|false` (e il claim `admin` nel JWT): serve solo a mostrare le schermate, il ruolo lo controlla sempre il server.

### Primo admin

Creato all'avvio del backend dalle variabili `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `ADMIN_BOOTSTRAP_NICKNAME`, `ADMIN_BOOTSTRAP_BIRTH_DATE` (in `.env`), **solo se nel database non esiste ancora nessun admin**: ai riavvii successivi non fa nulla e lo scrive nel log. Con le variabili vuote è disattivato. Gli altri admin si creano con `POST /api/backoffice/admin-users`.
Dopo il primo accesso conviene cambiare la password; prima della consegna le credenziali vanno tolte da `.env` (che è tracciato da git) e ruotate.

| Area | Endpoint | Metodo | Risultato |
|---|---|---|---|
| Utenti admin | `/api/backoffice/admin-users` | `POST` | Crea `AppUser` ADMIN e relativo `Player` completo; `201` |
| Carte | `/api/backoffice/cards` | `GET` | Lista tutte le definizioni, attive e inattive |
| Carte | `/api/backoffice/cards/{id}` | `GET` | Dettaglio backoffice di una definizione |
| Carte | `/api/backoffice/cards` | `POST` | Crea una definizione carta; `201` |
| Carte | `/api/backoffice/cards/{id}` | `PUT` | Aggiorna una definizione carta |
| Carte | `/api/backoffice/cards/{id}` | `DELETE` | Soft delete: imposta `active=false`; `204` |
| Carte | `/api/backoffice/cards/{id}/restore` | `POST` | Ripristina una definizione; `200` |
| Pacchetti | `/api/backoffice/packs` | `GET` | Lista tutti i pacchetti |
| Pacchetti | `/api/backoffice/packs/{id}` | `GET` | Dettaglio pacchetto con slot e star odds |
| Pacchetti | `/api/backoffice/packs` | `POST` | Crea pacchetto, slot e probabilità; `201` |
| Pacchetti | `/api/backoffice/packs/{id}` | `PUT` | Sostituisce configurazione del pacchetto |
| Pacchetti | `/api/backoffice/packs/{id}/retire` | `POST` | Ritira il pacchetto senza cancellarne lo storico; `204` |
| Pacchetti | `/api/backoffice/packs/{id}/restore` | `POST` | Ripristina un pacchetto ritirato |
| Pacchetti | `/api/backoffice/packs/{id}` | `DELETE` | Hard delete solo se il pacchetto non ha aperture storiche; altrimenti `409` |

### Sicurezza

- `401 UNAUTHORIZED`: token mancante, invalido o scaduto.
- `404 RESOURCE_NOT_FOUND`: risorsa non trovata, **oppure utente autenticato senza ruolo `ADMIN`**.
- `409`: `CARD_DEFINITION_ALREADY_EXISTS`, `INVALID_CARD_DEFINITION`, `CARD_REQUIRED_BY_GAME` (carte), `PACK_CODE_TAKEN`, `INVALID_PACK_CONFIGURATION` (pacchetti), `CONFLICT` (eliminazione bloccata dallo storico).
- `400 VALIDATION_ERROR`: corpo o parametri non validi (con `fieldErrors`). Nei pacchetti `price`, `active` e `sortOrder` sono obbligatori e le probabilità hanno al massimo 4 decimali.
- Ogni operazione che cambia catalogo, pacchetti, missioni o admin scrive una riga sul logger `AUDIT` (`docker compose logs backend | grep AUDIT`).

### Configurazioni non valide

- Un pacchetto non si salva (né si ripristina) se una rarità che può far uscire (slot fissi, o Stella con probabilità > 0) non ha carte attive.
- Una carta non si disattiva (e non si cambia tipo, segno o pianeta) se serve al gioco: carte del Sole (prima carta di ogni account), Cielo di Ermes (allenamento), ultimo Ascendente attivo, ultima carta attiva di una rarità che un pacchetto in vendita può far uscire.
- La registrazione sceglie le carte iniziali solo tra quelle attive.

### Regole di conservazione

- Le carte vengono disattivate, non eliminate fisicamente: `CardDefinition` resta referenziabile da collezioni, mazzi, aperture e snapshot.
- Le carte inattive non devono comparire nel catalogo pubblico o essere selezionate come nuove carte operative.
- I pacchetti ritirati non vengono eliminati: restano disponibili nella cronologia e nelle aperture già effettuate.
- Modifiche ai pacchetti si applicano alle configurazioni future; gli `PackOpening` già creati restano immutati.

## Sicurezza delle richieste (B19)

- **CSRF, controllo dell'origine.** Le richieste che modificano dati (POST, PUT, PATCH, DELETE sotto `/api`) inviate con i cookie di sessione (`za_access`, `za_refresh`: anche refresh e logout) devono avere l'header `Origin` (o, in mancanza, `Referer`) di un'origine ammessa; con un'origine diversa rispondono `403 CSRF_ORIGIN_REJECTED`. Le richieste con `Authorization: Bearer` non sono controllate. Origini ammesse: `ALLOWED_ORIGINS` (default `FRONTEND_BASE_URL`, `http://localhost:5173`, `http://localhost:8081`). Il browser manda già `Origin`: il frontend non deve cambiare nulla.
- **Rate limit su `GET /api/auth/nickname-available`.** Al massimo 30 richieste al minuto per IP (`NICKNAME_RATE_LIMIT`, `NICKNAME_RATE_WINDOW`), poi `429 TOO_MANY_REQUESTS` con l'header `Retry-After` (secondi). IP del client: `X-Real-IP` (che nginx sovrascrive sempre con l'indirizzo reale) se la richiesta arriva da un indirizzo interno, altrimenti l'indirizzo della connessione; `X-Forwarded-For` non si usa perché il client lo può falsificare. In produzione la porta del backend non va esposta: solo nginx. I contatori sono in memoria (una sola istanza del backend).
- **Rate limit su `POST /api/auth/password-reset`.** Stesso filtro (`IpRateLimitFilter`), contatori separati: al massimo 5 richieste ogni 15 minuti per IP (`PASSWORD_RESET_RATE_LIMIT`, `PASSWORD_RESET_RATE_WINDOW`), poi `429`. In più, per account: entro 1 minuto dall'ultima richiesta (`PASSWORD_RESET_COOLDOWN`) non parte nessuna email e il link già inviato resta valido; la risposta resta `204`, così non si capisce se l'email esiste.

### Sfide nel backoffice

- Non esistono endpoint CRUD backoffice per `/api/backoffice/challenges/**`.
- Le sfide restano gestite esclusivamente dagli endpoint player esistenti sotto `/api/challenges/**`.
- Gli admin non possono creare, modificare o cancellare sfide direttamente in questa fase.
- Una revisione futura può aggiungere sola lettura oppure cancellazione amministrativa `PENDING -> CANCELLED`, senza cambiare direttamente match, deck snapshot o stato del motore.
