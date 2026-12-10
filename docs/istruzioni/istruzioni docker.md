## PREREQUISITI

installate e avviate [docker desktop](https://www.docker.com/products/docker-desktop/) se non è già presente  
NB: sulla macchina virtuale non usate WSL2

## COMANDI
i comandi devono essere lanciati dalla cartella root con `docker-compose.yml`

al primo avvio creare il `.env` dal modello (`cp .env.example .env`) e riempire i valori `<...>`: il `.env` contiene segreti e non va committato

```bash
docker compose up --build -d
```
**avvia tutti i container**  
senza `-d` potete vedere i log nel terminale

```bash
docker compose down
```
**ferma tutti i container**  
con `-v` azzera i dati del database

## EXTRA
potete usare docker desktop per controllare lo stato dei container  
**se avviate un container da docker desktop non verifica se il codice sorgente è cambiato**
```bash
docker compose ps          # show running containers and their health
docker compose logs -f     # follow logs of all services (Ctrl+C to exit)
docker compose logs -f backend   # follow logs of one service
```
## VARIABILI D'AMBIENTE · AUTENTICAZIONE
si impostano nel file `.env` (docker compose le passa al backend)

| variabile           | default | significato |
|---------------------|---------|-------------|
| `JWT_SECRET_KEY`    | —       | chiave (base64) per firmare i JWT, obbligatoria |
| `JWT_ACCESS_TTL`    | `PT15M` | durata dell'access token e del cookie `za_access` |
| `JWT_REFRESH_TTL`   | `P7D`   | durata del refresh token e del cookie `za_refresh` |
| `JWT_COOKIE_SECURE` | `true`  | attributo `Secure` dei cookie di autenticazione |

- le durate sono in formato ISO-8601: `PT15M` = 15 minuti, `PT8H` = 8 ore, `P7D` = 7 giorni
- in sviluppo si lavora in http: nel `.env` `JWT_COOKIE_SECURE=false`, altrimenti il browser non rimanda i cookie. In produzione (https) va lasciato a `true`
- `JWT_EXPIRATION_MS` non esiste più: è sostituita da `JWT_ACCESS_TTL`

## VARIABILI D'AMBIENTE · EMAIL (RECUPERO PASSWORD)
si impostano nel file `.env`. Di default il backend manda le email a **Mailpit**, un server SMTP finto avviato dal docker compose: accetta ogni email (anche verso indirizzi inventati come `vega@zodiax.test`), non la invia davvero e la mostra su http://localhost:8025

| variabile            | default                 | significato |
|----------------------|-------------------------|-------------|
| `MAIL_HOST`          | `mailpit`               | host SMTP |
| `MAIL_PORT`          | `1025`                  | porta SMTP |
| `MAIL_USERNAME`      | vuoto                   | utente SMTP (vuoto con Mailpit) |
| `MAIL_PASSWORD`      | vuoto                   | password SMTP (vuota con Mailpit) |
| `MAIL_SMTP_AUTH`     | `false`                 | autenticazione SMTP |
| `MAIL_SMTP_STARTTLS` | `false`                 | STARTTLS |
| `MAIL_FROM`          | `no-reply@zodiax.test`  | mittente delle email |
| `FRONTEND_BASE_URL`  | `http://localhost:8080` | base del link nell'email: `{FRONTEND_BASE_URL}/reset-password?token=...` |
| `PASSWORD_RESET_TTL` | `PT30M`                 | validità del link di recupero (ISO-8601) |
| `MAILPIT_UI_PORT`    | `8025`                  | porta della pagina web di Mailpit |

- per mandare email vere basta cambiare il `.env`, senza toccare il codice. Esempio con Gmail (serve una "password per le app" dell'account Google): `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME=indirizzo@gmail.com`, `MAIL_PASSWORD=<password per le app>`, `MAIL_SMTP_AUTH=true`, `MAIL_SMTP_STARTTLS=true`, `MAIL_FROM=indirizzo@gmail.com`
- le credenziali SMTP vere non vanno committate
