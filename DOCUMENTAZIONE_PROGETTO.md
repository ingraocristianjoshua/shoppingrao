# Documentazione Tecnica Completa — `shoppingrao.it` (WSDA A.A. 2026-27)

> **Nota:** Questo file è **solo per studio e preparazione all'esame orale**. Si trova nella root del progetto e **NON va consegnato** (la consegna richiede esclusivamente le due cartelle `src/main`).

---

## 1. Panoramica e Architettura Generale

Il progetto implementa una piattaforma e-commerce completa composta da **due servizi web indipendenti** con **due database MySQL 8.4 distinti**, in linea con il paradigma a microservizi:

- **Nessun accesso incrociato ai database:** ogni servizio conosce e interroga **solo** il proprio database.
- **Comunicazione esplicita via HTTP XML:** quando il Servizio 1 ha bisogno dei dati autorevoli di un prodotto (es. aggiunta al carrello), effettua una richiesta `GET /api/prodotti/{id}` verso il Servizio 2.
- **Architettura stratificata:** entrambi i servizi separano chiaramente i livelli `controller` → `service` → `repository`/`dao` → `model`.

```text
                        ┌────────────────────────────────────┐
                        │   Browser (HTML5 + CSS3 + jQuery)  │
                        │ index / carrello / ordini / conferma│
                        └─────────┬─────────────────┬────────┘
                                  │                 │
         HTTP (API XML + Static)  │                 │ HTTP (AJAX XML + CORS)
                                  ▼                 ▼
┌─────────────────────────────────────────┐   ┌──────────────────────────────────────────┐
│  Servizio 1: carrello-ordini-service    │   │  Servizio 2: archivio-prodotti-service   │
│  Spring Boot 3.4.5 (Tomcat embedded)    │   │  Jakarta EE 10 (Tomcat 10.1 standalone)  │
│  Porta: 8080                            │   │  Porta: 8081 (/archivio-prodotti)        │
│                                         │   │                                          │
│  - CarrelloController                   │   │  - ProdottoApiServlet (pubblica, no auth)│
│  - OrdiniController                     │   │  - LoginServlet / LogoutServlet          │
│  - CarrelloService / OrdineService      │   │  - AdminAuthFilter (sessione loggedIn)   │
│  - UtenteService (guest oggi, multi-    │   │  - AdminProdottiServlet (CRUD)           │
│    utenza pronta per Rilascio 3)        │   │  - ModificaProdottoServlet (MVC + JSP)   │
│  - ArchivioProdottiClient (RestTemplate)├──►│  - ProdottoService -> JdbcProdottoDao    │
│  - Spring Data JPA / Hibernate          │   │  - XmlResponseBuilder                    │
└───────────────────┬─────────────────────┘   └────────────────────┬─────────────────────┘
                    │ JDBC                                         │ JDBC
                    ▼                                              ▼
      ┌───────────────────────────┐                  ┌───────────────────────────┐
      │   MySQL 8.4 (Docker)      │                  │   MySQL 8.4 (Docker)      │
      │   localhost:3308          │                  │   localhost:3307          │
      │   DB: carrello_ordini_db  │                  │   DB: archivio_prodotti_db│
      └───────────────────────────┘                  └───────────────────────────┘
```

### Ruolo di Apache Tomcat
**Apache Tomcat** è il **Servlet Container** che riceve le richieste HTTP dal browser, le instrada alle classi Java (Servlet/Controller), compila le pagine JSP e restituisce risposte HTTP (HTML o XML):
- Nel **Servizio 2 (Jakarta EE)** è un Tomcat **standalone** (`tomcat:10.1-jdk21-temurin` in Docker su porta `8081`) in cui viene deployato il file `archivio-prodotti.war`.
- Nel **Servizio 1 (Spring Boot)** è un Tomcat **embedded** dentro il file `.jar`, avviato automaticamente su porta `8080`.

---

## 2. Database MySQL 8.4 (Docker Compose)

Entrambi i database girano in container Docker separati definiti in `docker-compose.yml` con charset `utf8mb4`:

| Servizio | Container | Host / Porta | Database | Utente / Password | Script Init |
|---|---|---|---|---|---|
| Carrello & Ordini | `shoppingrao-db-carrello` | `localhost:3308` | `carrello_ordini_db` | `carrello_user` / `carrello_pass` | `docker/db-carrello/init.sql` |
| Archivio Prodotti | `shoppingrao-db-archivio` | `localhost:3307` | `archivio_prodotti_db` | `archivio_user` / `archivio_pass` | `docker/db-archivio/init.sql` |

### 2.1 Schema `carrello_ordini_db` (Servizio 1 — Spring Data JPA)
Pensato **già per la futura multi-utenza con login (Rilascio 3)**:
- **`utenti`**: `id`, `username`, `email`, `password_hash`, `nome_completo`, `ruolo`, `attivo`, `data_creazione`. (Nel Rilascio 2 viene usato un utente `guest` di default.)
- **`carrello_elementi`**: `id`, `utente_id` (FK → `utenti`), `id_prodotto`, `nome`, `prezzo_unitario`, `quantita`, `immagine`, `data_aggiunta`. Vincolo `UNIQUE (utente_id, id_prodotto)`.
- **`ordini`**: `id`, `utente_id` (FK → `utenti`), `data_ordine`, `stato`, `totale_complessivo`, `note`.
- **`ordine_elementi`**: `id`, `ordine_id` (FK → `ordini`), `id_prodotto`, `nome`, `prezzo_unitario`, `quantita`, `immagine`.

### 2.2 Schema `archivio_prodotti_db` (Servizio 2 — JDBC)
- **`prodotti`**:
  - *Campi esportati negli XML pubblici:* `id`, `categoria`, `nome`, `descrizione`, `prezzo`, `marca`, `immagine`, `disponibilita`.
  - *Campi interni **NON** esportati negli XML:* `sku` (UNIQUE), `quantita_stock`, `attivo`, `note_interne`, `data_creazione`, `data_aggiornamento`.
  - Popolamento iniziale: **18 prodotti** (6 `elettronica`, 6 `libri`, 6 `abbigliamento`).

---

## 3. Servizio 1: `carrello-ordini-service` (Spring Boot)

### Struttura package (`src/main/java/it/shoppingrao/carrello/`)
- `CarrelloOrdiniApplication.java` — Entry point Spring Boot.
- `config/AppConfig.java` — Configura il bean `RestTemplate` con base URL del Servizio 2 (`archivio.service.base-url`).
- `model/` — Entità JPA: `Utente`, `CarrelloElemento`, `Ordine`, `OrdineElemento`.
- `repository/` — Interfacce Spring Data JPA: `UtenteRepository`, `CarrelloElementoRepository`, `OrdineRepository`.
- `client/` — `ArchivioProdottiClient` e `ProdottoEsternoDto`: chiama `GET /api/prodotti/{id}` sul Servizio 2 e fa parsing sicuro XML (con XXE disabilitato).
- `service/` — `UtenteService`, `CarrelloService`, `OrdineService` (logica di business transazionale).
- `xml/XmlSerializerService.java` — Serializza carrello, storico ordini, dettaglio ordine, conferma checkout ed errori in formato XML con escape sicuro.
- `controller/` — `CarrelloController` (`/api/carrello`), `OrdiniController` (`/api/ordini`).
- `exception/` — `GlobalExceptionHandler` (`@RestControllerAdvice`) + eccezioni di dominio (`RichiestaNonValidaException`, `RisorsaNonTrovataException`, `ServizioEsternoException`).

### API REST XML del Servizio 1 (`http://localhost:8080`)
| Metodo | Endpoint | Descrizione | Risposta |
|---|---|---|---|
| `GET` | `/api/carrello[?sync=true\|false]` | Legge il carrello dal DB; con `sync=true` (default) riallinea prezzi e disponibilità dal Servizio 2 (avvisi negli header `X-Carrello-Avvisi` / `X-Carrello-Non-Disponibili`, body XML conforme a `carrello.xsd`) | `200` XML `<carrello>` |
| `POST` | `/api/carrello` (`idProdotto`, `quantita`) | Interroga Servizio 2, verifica disponibilità, salva/incrementa su DB | `200` XML `<carrello>` |
| `PUT` | `/api/carrello/{idProdotto}?quantita=N` | Aggiorna la quantità (1–99) | `200` XML `<carrello>` |
| `DELETE` | `/api/carrello/{idProdotto}` | Rimuove il prodotto dal carrello | `200` XML `<carrello>` |
| `POST` | `/api/ordini/checkout` | Salva l'ordine + righe, svuota il carrello | `201` XML `<ordineConfermato>` |
| `GET` | `/api/ordini` | Elenco storico ordini ordinati dal più recente | `200` XML `<ordini>` |
| `GET` | `/api/ordini/{idOrdine}` | Dettaglio singolo ordine in formato analogo al carrello | `200` XML `<ordine>` |

### Front-End (`src/main/resources/static/`)
- **`index.html` + `js/prodotti.js`**: catalogo prodotti, selezione categoria via AJAX XML dal Servizio 2 (`8081`), ricerca multi-campo in tempo reale, ordinamento client-side (4 criteri), modale dettagli, aggiunta reale al carrello (`POST /api/carrello`) e pulsante **Ordini precedenti** accanto al carrello.
- **`carrello.html` + `js/carrello.js`**: carica il carrello da `GET /api/carrello`, modifica quantità (`PUT`), rimozione (`DELETE`), checkout reale (`POST /api/ordini/checkout`).
- **`ordini.html` + `js/ordini.js`**: storico ordini, espansione on-demand dei dettagli via `GET /api/ordini/{id}`, pulsante **Aggiungi al carrello** per riordinare ogni articolo.
- **`conferma.html` + `js/conferma.js`**: riepilogo numero ordine e totale dopo il checkout.
- **`js/common.js`**: configurazione endpoint, escaping HTML, parsing XML `<errore>`, toast di notifica non bloccanti, aggiornamento badge carrello.

---

## 4. Servizio 2: `archivio-prodotti-service` (Jakarta EE)

### Configurazione esterna (`src/main/resources/config.properties`)
Nessuna credenziale o URL del database è hard-coded nel codice Java:
- `db.driver`, `db.url`, `db.username`, `db.password`
- `admin.username` (`admin`), `admin.password` (`wsda2026`)
- `api.random.limit` (`15`) — limite predefinito per `GET /api/prodotti?categoria=...` quando `limit` è omesso (override via `ARCHIVIO_API_RANDOM_LIMIT`)

`AppConfig.java` legge `config.properties` e supporta override opzionale tramite variabili d'ambiente (usato da Docker Compose per collegarsi a `db-archivio:3306`).

### Struttura package (`src/main/java/it/shoppingrao/archivio/`)
- `config/` — `AppConfig`, `DatabaseConnectionManager`.
- `model/Prodotto.java` — Bean/Model MVC con campi XML e campi interni.
- `dao/` — `ProdottoDao` (interfaccia) e `JdbcProdottoDao` (query SQL parametrizzate con `PreparedStatement`, `ORDER BY RAND()`).
- `service/` — `ProdottoService` (validazione campi e categorie), `ValidationException`, `NotFoundException`.
- `util/XmlResponseBuilder.java` — Genera XML conforme a `prodotti.xsd` escludendo i campi interni.
- `filter/` — `CorsFilter` (su `/api/*` per permettere chiamate da `localhost:8080`) e `AdminAuthFilter` (su `/admin/*` per verificare `session.getAttribute("loggedIn")`).
- `controller/`:
  - `ProdottoApiServlet` (`/api/prodotti/*`) — API pubbliche XML senza autenticazione.
  - `LoginServlet` (`/admin/login`) — Verifica credenziali da config e setta `loggedIn = true` in `HttpSession`.
  - `LogoutServlet` (`/admin/logout`) — Chiama `session.invalidate()`.
  - `AdminProdottiServlet` (`/admin/prodotti`, `/admin/prodotti/nuovo`, `/admin/prodotti/elimina`).
  - `ModificaProdottoServlet` (`/admin/prodotti/modifica`) — **Pattern MVC** completo (`doGet` carica il Model e fa `forward` alla JSP; `doPost` valida, aggiorna il DB e applica redirect PRG).

### Viste JSP (`src/main/webapp/WEB-INF/views/`)
- `admin/login.jsp`, `admin/prodotti.jsp`, `admin/nuovo-prodotto.jsp`, `admin/modifica-prodotto.jsp`, `admin/_prodotto-form-fields.jsp`, `error.jsp`.
- Foglio di stile dedicato: `webapp/css/admin.css`.

### API Pubbliche XML del Servizio 2 (`http://localhost:8081/archivio-prodotti`)
| Metodo | Endpoint | Descrizione | Autenticazione |
|---|---|---|---|
| `GET` | `/api/prodotti[?limit=N]` | Restituisce tutti i prodotti attivi in XML (limite opzionale, range `1–50`) | No |
| `GET` | `/api/prodotti?categoria={elettronica\|libri\|abbigliamento}[&limit=N]` | Estrae prodotti casuali della categoria in XML (`ORDER BY RAND()`; default `api.random.limit=15`, range `1–50`) | No |
| `GET` | `/api/prodotti/{id}` | Dettaglio XML di un singolo prodotto | No |

---

## 5. Gestione degli Errori

- **Back-end Servizio 1:** `GlobalExceptionHandler` restituisce codici HTTP semantici (`400`, `404`, `503` se il Servizio 2 non risponde, `500`) con body XML `<errore><codice>...</codice><messaggio>...</messaggio></errore>`.
- **Back-end Servizio 2:** `ProdottoApiServlet` restituisce errori XML strutturati (`400`, `404`, `500`); `web.xml` indirizza gli errori HTML `404`/`500` a `error.jsp`.
- **Front-end:** `common.js` legge il tag `<messaggio>` dagli errori XML e li mostra all'utente tramite **toast** o banner informativi (zero `alert()`).

---

## 6. Comandi Utili per Avvio, Stop e Ispezione

```bash
# 1. Avviare i 2 MySQL 8.4 + Tomcat 10.1 (dalla root del progetto)
docker compose up -d

# 2. Ricompilare il WAR di Servizio 2 (solo se modifichi file Java/JSP)
cd archivio-prodotti-service && ./mvnw -B clean package

# 3. Avviare Servizio 1 (Spring Boot)
cd carrello-ordini-service && ./mvnw spring-boot:run

# 4. Controllare i container attivi
docker compose ps

# 5. Fermare i container (mantenendo i dati)
docker compose down

# 6. Aprire console MySQL
docker exec -it shoppingrao-db-archivio mysql -u archivio_user -parchivio_pass archivio_prodotti_db
docker exec -it shoppingrao-db-carrello mysql -u carrello_user -pcarrello_pass carrello_ordini_db
```

---

## 7. Consegna (Scadenza: 30 Dicembre 2026, 23:59)

Condividere su OneDrive con **`marco.lacascia@unipa.it`** **ESCLUSIVAMENTE** le due cartelle `src/main`:
1. `archivio-prodotti-service/src/main`
2. `carrello-ordini-service/src/main`

**NON condividere** le intere cartelle dei progetti, `target/`, `docker-compose.yml` o questo file di documentazione.

---

## 8. Punti Chiave per l'Esame Orale

1. **Perché due database separati?** Per garantire il disaccoppiamento tra microservizi: nessun servizio dipende dallo schema interno dell'altro.
2. **Come comunicano i due servizi?** Esclusivamente via HTTP XML tramite `ArchivioProdottiClient` (Spring `RestTemplate`), che chiama `GET /api/prodotti/{id}` su porta `8081`.
3. **Come funziona la multi-utenza futura?** `carrello_elementi` e `ordini` hanno già la foreign key `utente_id` verso la tabella `utenti`. Oggi `UtenteService` restituisce l'utente `guest`; nel Rilascio 3 basterà leggere l'utente autenticato dalla sessione.
4. **Come funziona il login admin?** `LoginServlet` confronta le credenziali lette da `config.properties` e salva `session.setAttribute("loggedIn", Boolean.TRUE)`. `AdminAuthFilter` controlla questo attributo su ogni richiesta a `/admin/*`; `LogoutServlet` chiama `session.invalidate()`.
5. **Dov'è il pattern MVC?** Nella modifica prodotti dell'area Admin: `ModificaProdottoServlet` (**Controller**) recupera/aggiorna il bean `Prodotto` (**Model**) tramite `ProdottoService` e `JdbcProdottoDao`, e fa `forward` a `modifica-prodotto.jsp` (**View**).
6. **Come sono protette le query SQL?** Tutti gli accessi JDBC usano `PreparedStatement` con parametri posizionali (`?`), prevenendo SQL injection.
