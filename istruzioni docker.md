## PREREQUISITI

installate e avviate [docker desktop](https://www.docker.com/products/docker-desktop/) se non è già presente  
NB: sulla macchina virtuale non usate WSL2

## COMANDI
i comandi devono essere lanciati dalla cartella root con `docker-compose.yml`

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
