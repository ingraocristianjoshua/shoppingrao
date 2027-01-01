# Documentazione Tecnica Completa — `shoppingrao.it` (WSDA A.A. 2026-27)

> **Nota:** Questo file è **solo per studio e preparazione all'esame orale**. Si trova nella root del progetto e **NON va consegnato** (cosa consegnare: sezione 7). Aggiornato al **terzo rilascio**.

---

## 1. Panoramica e Architettura Generale

Il progetto implementa una piattaforma e-commerce completa composta da **due servizi web indipendenti** con **due database MySQL 8.4 distinti**, in linea con il paradigma a microservizi:

- **Nessun accesso incrociato ai database:** ogni servizio conosce e interroga **solo** il proprio database.
- **Comunicazione esplicita via HTTP XML:** quando il Servizio 1 ha bisogno dei dati autorevoli di un prodotto (es. aggiunta al carrello), effettua una richiesta `GET /api/prodotti/{id}` verso il Servizio 2.
- **Architettura stratificata:** entrambi i servizi separano chiaramente i livelli `controller` → `service` → `repository`/`dao` → `model`.

```text
                        ┌────────────────────────────────────┐
                        │   Browser (HTML5 + CSS3 + jQuery)  │
                        │ catalogo, carrello, ordini, login, │
                        │ registrazione, profilo, admin      │
                        └─────────┬─────────────────┬────────┘
                                  │                 │
      HTTP (XML + JSON + Static)  │                 │ HTTP (AJAX XML + CORS)
                                  ▼                 ▼
┌─────────────────────────────────────────┐   ┌──────────────────────────────────────────┐
│  Servizio 1: carrello-ordini-service    │   │  Servizio 2: archivio-prodotti-service   │
│  Spring Boot 3.4.5 (Tomcat embedded)    │   │  Jakarta EE 10 (Tomcat 10.1 standalone)  │
│  Porta: 8080                            │   │  Porta: 8081 (/archivio-prodotti)        │
│                                         │   │                                          │
│  - Spring Security (SecurityConfig)     │   │  - ProdottoApiServlet (pubblica, no auth)│
│  - Auth / Profilo / AdminController     │   │  - LoginServlet / LogoutServlet          │
│  - CarrelloController, OrdiniController │   │  - AdminAuthFilter (sessione loggedIn)   │
│  - CarrelloService / OrdineService      │   │  - AdminProdottiServlet (CRUD)           │
│  - UtenteService (utente autenticato)   │   │  - ModificaProdottoServlet (MVC + JSP)   │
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
Ogni carrello e ogni ordine appartiene a un utente registrato:
- **`utenti`**: `id`, `username`, `email`, `password_hash`, `nome_completo`, `ruolo`, `attivo`, `data_creazione`. `ruolo` vale `CUSTOMER` o `ADMIN`; `password_hash` contiene l'hash BCrypt, mai la password. Il database parte senza utenti: l'amministratore lo crea `AdminInitializer` all'avvio.
- **`carrello_elementi`**: `id`, `utente_id` (FK → `utenti`), `id_prodotto`, `nome`, `prezzo_unitario`, `quantita`, `immagine`, `data_aggiunta`. Vincolo `UNIQUE (utente_id, id_prodotto)`.
- **`ordini`**: `id`, `utente_id` (FK → `utenti`), `data_ordine`, `stato`, `totale_complessivo`, `note`.
- **`ordine_elementi`**: `id`, `ordine_id` (FK → `ordini`), `id_prodotto`, `nome`, `prezzo_unitario`, `quantita`, `immagine`.

### 2.2 Schema `archivio_prodotti_db` (Servizio 2 — JDBC)
- **`prodotti`**:
  - *Campi esportati negli XML pubblici:* `id`, `categoria`, `nome`, `descrizione`, `prezzo`, `marca`, `immagine`, `disponibilita`.
  - *Campi interni **NON** esportati negli XML:* `sku` (UNIQUE), `quantita_stock`, `attivo`, `note_interne`, `data_creazione`, `data_aggiornamento`.
  - Popolamento iniziale: **30 prodotti** (10 `elettronica`, 10 `libri`, 10 `abbigliamento`).

---

## 3. Servizio 1: `carrello-ordini-service` (Spring Boot)

### Struttura package (`src/main/java/it/shoppingrao/carrello/`)
- `CarrelloOrdiniApplication.java` — Entry point Spring Boot.
- `config/AdminInitializer.java` — All'avvio crea l'amministratore di prova se non esiste già.
- `config/AppConfig.java` — Configura il bean `RestTemplate` con base URL del Servizio 2 (`archivio.service.base-url`).
- `model/` — Entità JPA: `Utente`, `CarrelloElemento`, `Ordine`, `OrdineElemento`.
- `repository/` — Interfacce Spring Data JPA: `UtenteRepository`, `CarrelloElementoRepository`, `OrdineRepository`.
- `client/` — `ArchivioProdottiClient` e `ProdottoEsternoDto`: chiama `GET /api/prodotti/{id}` sul Servizio 2 e fa parsing sicuro XML (con XXE disabilitato).
- `security/` — `SecurityConfig` (regole di accesso), `CustomUserDetailsService` (carica l'utente dal DB), `ActiveUserFilter` (ricontrolla l'account a ogni richiesta), `SecurityResponseUtils` (risposte 401/403).
- `dto/` — Oggetti di scambio: `RegistrazioneRequest`, `LoginRequest`, `ProfiloAggiornamentoRequest`, `UtenteDto` (senza password) e quelli di carrello e ordini.
- `service/` — `UtenteService` (registrazione, profilo, amministrazione, utente corrente), `CarrelloService`, `OrdineService` (logica di business transazionale).
- `xml/XmlSerializerService.java` — Serializza carrello, storico ordini, dettaglio ordine, conferma checkout ed errori in formato XML con escape sicuro.
- `controller/` — `AuthController` (`/api/auth`), `ProfiloController` (`/api/profilo`), `AdminController` (`/api/admin/utenti`), `CarrelloController` (`/api/carrello`), `OrdiniController` (`/api/ordini`).
- `exception/` — `GlobalExceptionHandler` (`@RestControllerAdvice`) + eccezioni di dominio (`RichiestaNonValidaException`, `ConflittoRisorsaException`, `RisorsaNonTrovataException`, `ServizioEsternoException`).

### API REST XML del Servizio 1 (`http://localhost:8080`)
Tutte richiedono il login: senza sessione rispondono `401`.

| Metodo | Endpoint | Descrizione | Risposta |
|---|---|---|---|
| `GET` | `/api/carrello[?sync=true\|false]` | Legge il carrello dal DB; con `sync=true` (default) riallinea prezzi e disponibilità dal Servizio 2 (avvisi negli header `X-Carrello-Avvisi` / `X-Carrello-Non-Disponibili`, body XML conforme a `carrello.xsd`) | `200` XML `<carrello>` |
| `POST` | `/api/carrello` (`idProdotto`, `quantita`) | Interroga Servizio 2, verifica disponibilità, salva/incrementa su DB | `200` XML `<carrello>` |
| `PUT` | `/api/carrello/{idProdotto}?quantita=N` | Aggiorna la quantità (1–99) | `200` XML `<carrello>` |
| `DELETE` | `/api/carrello/{idProdotto}` | Rimuove il prodotto dal carrello | `200` XML `<carrello>` |
| `POST` | `/api/ordini/checkout` | Salva l'ordine + righe, svuota il carrello | `201` XML `<ordineConfermato>` |
| `GET` | `/api/ordini` | Elenco storico ordini ordinati dal più recente | `200` XML `<ordini>` |
| `GET` | `/api/ordini/{idOrdine}` | Dettaglio singolo ordine in formato analogo al carrello | `200` XML `<ordine>` |

### API REST JSON del Servizio 1 (Rilascio 3)
| Metodo | Endpoint | Descrizione | Accesso |
|---|---|---|---|
| `POST` | `/api/auth/register` | Crea un account `CUSTOMER` (`201`; `400` dati non validi; `409` username o email già in uso) | Pubblico |
| `POST` | `/api/auth/login` | Autentica e apre la sessione (`401` credenziali errate; `403` account disabilitato) | Pubblico |
| `POST` | `/api/auth/logout` | Invalida la sessione | Pubblico |
| `GET` | `/api/auth/me` | Dice al front-end se c'è un utente autenticato | Pubblico |
| `GET` / `PUT` | `/api/profilo` | Legge / modifica nome, email e password **del proprio** profilo | Autenticato |
| `GET` | `/api/admin/utenti` | Elenco degli account ordinari | `ADMIN` |
| `PATCH` | `/api/admin/utenti/{id}/disabilita` e `/abilita` | Blocca / riattiva un account ordinario | `ADMIN` |
| `DELETE` | `/api/admin/utenti/{id}` | Cancella l'account con il suo carrello e i suoi ordini | `ADMIN` |

### Front-End (`src/main/resources/static/`)
- **`login.html` e `register.html` + `js/auth.js`**: accesso e registrazione; dopo il login l'admin va su `admin.html`, gli altri sul catalogo.
- **`profilo.html` + `js/profilo.js`**: consultazione e modifica dei propri dati; username, ruolo e stato sono in sola lettura.
- **`admin.html` + `js/admin.js`**: elenco utenti con Disabilita/Abilita ed Elimina (con conferma).
- **`index.html` + `js/prodotti.js`**: catalogo prodotti, selezione categoria via AJAX XML dal Servizio 2 (`8081`), ricerca multi-campo in tempo reale, ordinamento client-side (4 criteri, oltre all'ordine casuale iniziale), modale dettagli, aggiunta reale al carrello (`POST /api/carrello`) e pulsante **Ordini precedenti** accanto al carrello.
- **`carrello.html` + `js/carrello.js`**: carica il carrello da `GET /api/carrello`, modifica quantità (`PUT`), rimozione (`DELETE`), checkout reale (`POST /api/ordini/checkout`).
- **`ordini.html` + `js/ordini.js`**: storico ordini, espansione on-demand dei dettagli via `GET /api/ordini/{id}`, pulsante **Aggiungi al carrello** per riordinare ogni articolo.
- **`conferma.html` + `js/conferma.js`**: riepilogo numero ordine e totale dopo il checkout.
- **`js/common.js`**: configurazione endpoint, escaping HTML, parsing XML `<errore>`, toast di notifica non bloccanti, aggiornamento badge carrello, menu dell'utente nell'header, logout e invio del token CSRF.

### Sicurezza e multi-utenza (Rilascio 3)
**Registrazione.** `UtenteService.registraUtente` valida i dati, controlla che username ed email siano liberi, cifra la password con BCrypt e imposta **sempre** il ruolo `CUSTOMER`. `RegistrazioneRequest` non ha un campo ruolo: se qualcuno lo aggiunge alla richiesta viene ignorato. La password va da 6 caratteri a 72 byte, il limite di BCrypt.

**Login, passo per passo.**
1. `AuthController` passa username e password all'`AuthenticationManager` di Spring Security.
2. `CustomUserDetailsService` carica l'utente dal DB via JPA; `BCryptPasswordEncoder` confronta la password con l'hash.
3. L'identità viene salvata nella sessione HTTP; il browser la ritrova con il cookie `JSESSIONID`. Se esisteva già una sessione, il suo ID cambia (difesa dalla *session fixation*).
4. La sessione viene registrata nel `SessionRegistry`, così l'admin può chiuderla.

**Regole di accesso (`SecurityConfig`).**
- Pubblici: catalogo, login, registrazione, file statici e `/api/auth/**`.
- Solo `ADMIN`: `/admin.html` e `/api/admin/**`.
- Tutto il resto richiede il login.
- Senza login: le API rispondono `401`, le pagine rimandano a `login.html`. Con il ruolo sbagliato: `403`.

**Protezione CSRF.** Impedisce a un altro sito di far partire operazioni a nome di un utente collegato, sfruttando il cookie di sessione che il browser allega da solo.
1. Spring Security (`CookieCsrfTokenRepository`) consegna al browser un token casuale nel cookie `XSRF-TOKEN`.
2. `common.js` lo legge e, con `ajaxSend`, lo copia nell'header `X-XSRF-TOKEN` di ogni `POST`, `PUT`, `PATCH` e `DELETE`.
3. Il server confronta cookie e header: se il token manca o è diverso risponde `403`. Le richieste `GET` non lo richiedono, perché non servono a compiere operazioni.

Un altro sito non può leggere il cookie, quindi non può compilare l'header.

**Separazione dei dati.** Il server non accetta mai un ID utente dal browser: lo ricava dalla sessione con `UtenteService.getUtenteCorrente()`. Gli ordini si cercano con `findByIdAndUtenteId`: chiedere l'ordine di un altro dà `404`, come se non esistesse.

**Disabilitazione e cancellazione.** L'account disabilitato resta nel DB con `attivo = false` e non può più fare login; quello cancellato sparisce insieme a carrello e ordini. In entrambi i casi le sessioni aperte vengono chiuse, e `ActiveUserFilter` ricontrolla l'account nel DB a ogni richiesta. L'admin può agire solo sugli account ordinari.

---

## 4. Servizio 2: `archivio-prodotti-service` (Jakarta EE)

### Configurazione esterna (`src/main/resources/config.properties`)
Nessuna credenziale o URL del database è hard-coded nel codice Java:
- `db.driver`, `db.url`, `db.username`, `db.password`
- `admin.username` (`admin`), `admin.password` (`wsda2026`)
- `api.random.limit` (`6`) — limite predefinito degli elenchi casuali (`GET /api/prodotti`, con o senza `categoria`) quando `limit` è omesso (override via `ARCHIVIO_API_RANDOM_LIMIT`)

`AppConfig.java` legge `config.properties` e supporta override opzionale tramite variabili d'ambiente (usato da Docker Compose per collegarsi a `db-archivio:3306`).

### Struttura package (`src/main/java/it/shoppingrao/archivio/`)
- `config/` — `AppConfig`, `DatabaseConnectionManager`.
- `model/Prodotto.java` — Bean/Model MVC con campi XML e campi interni.
- `dao/` — `ProdottoDao` (interfaccia) e `JdbcProdottoDao` (query SQL parametrizzate con `PreparedStatement`, `ORDER BY RAND()`).
- `service/` — `ProdottoService` (validazione campi e categorie), `ValidationException`, `NotFoundException`.
- `util/XmlResponseBuilder.java` — Genera XML conforme a `prodotti.xsd` escludendo i campi interni.
- `filter/` — `CorsFilter` (su `/api/*` per permettere chiamate da `localhost:8080`) e `AdminAuthFilter` (su `/admin/*` per verificare `session.getAttribute("loggedIn")`).
- `controller/`:
  - `ProdottoApiServlet` (`/api/prodotti/*`) e `CategorieApiServlet` (`/api/categorie`) — API pubbliche XML senza autenticazione.
  - `LoginServlet` (`/admin/login`) — Verifica credenziali da config e setta `loggedIn = true` in `HttpSession`.
  - `LogoutServlet` (`/admin/logout`) — Chiama `session.invalidate()`.
  - `AdminProdottiServlet` (`/admin/prodotti`, `/admin/prodotti/nuovo`, `/admin/prodotti/elimina`).
  - `ModificaProdottoServlet` (`/admin/prodotti/modifica`) — **Pattern MVC** completo (`doGet` carica il Model e fa `forward` alla JSP; `doPost` valida, aggiorna il DB e applica redirect PRG).

### Viste JSP (`src/main/webapp/WEB-INF/views/`)
- `admin/login.jsp`, `admin/prodotti.jsp`, `admin/nuovo-prodotto.jsp`, `admin/modifica-prodotto.jsp`, `admin/_prodotto-form-fields.jsp`, `error.jsp`.
- Foglio di stile dedicato: `webapp/css/admin.css`.
- **Protezione XSS:** i dati che arrivano dall'utente o dal DB si stampano con `<c:out>`, che trasforma `<`, `>` e le virgolette in testo innocuo. Vale anche per il parametro `categoria` nei link.
- **Protezione CSRF:** i form che modificano i prodotti contengono un token segreto (`csrfToken`) verificato dal server.

### API Pubbliche XML del Servizio 2 (`http://localhost:8081/archivio-prodotti`)
| Metodo | Endpoint | Descrizione | Autenticazione |
|---|---|---|---|
| `GET` | `/api/prodotti[?limit=N]` | Estrae prodotti casuali da tutte le categorie in XML (default `api.random.limit=6`, range `1–50`) | No |
| `GET` | `/api/prodotti?categoria={elettronica\|libri\|abbigliamento}[&limit=N]` | Estrae prodotti casuali della categoria in XML (`ORDER BY RAND()`; default `api.random.limit=6`, range `1–50`) | No |
| `GET` | `/api/prodotti/ricerca?q=testo[&categoria=...][&limit=N]` | Cerca nel DB per nome, descrizione o marca, in ordine alfabetico (equivale a `/api/prodotti?q=testo`; default e massimo 50) | No |
| `GET` | `/api/categorie` (o `/api/prodotti/categorie`) | Elenco XML delle categorie con prodotti attivi | No |
| `GET` | `/api/prodotti/{id}` | Dettaglio XML di un singolo prodotto | No |

---

## 5. Gestione degli Errori

- **Back-end Servizio 1:** `GlobalExceptionHandler` restituisce codici HTTP semantici (`400`, `401`, `403`, `404`, `409`, `503` se il Servizio 2 non risponde, `500`). Il body è XML `<errore><codice>...</codice><messaggio>...</messaggio></errore>` per carrello e ordini, JSON con gli stessi campi per le altre API.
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

## 7. Consegna (Scadenza: 17 Gennaio 2027, 23:59)

Condividere su OneDrive con **`marco.lacascia@unipa.it`** la sola cartella `shoppingrao-consegna-assignment3` (accanto alla repository, non dentro), che contiene:
1. `archivio-prodotti-service/` e `carrello-ordini-service/`, ciascuna con `src/main` e `pom.xml`
2. `ISTRUZIONI_CONSEGNA.md`, `docker-compose.yml` e `docker/`, per inizializzare i database

**NON condividere** le intere cartelle dei progetti, `target/` o questo file di documentazione.

---

## 8. Punti Chiave per l'Esame Orale

1. **Perché due database separati?** Per garantire il disaccoppiamento tra microservizi: nessun servizio dipende dallo schema interno dell'altro.
2. **Come comunicano i due servizi?** Esclusivamente via HTTP XML tramite `ArchivioProdottiClient` (Spring `RestTemplate`), che chiama `GET /api/prodotti/{id}` su porta `8081`.
3. **Come funziona la multi-utenza?** `carrello_elementi` e `ordini` hanno la foreign key `utente_id` verso `utenti`. `UtenteService.getUtenteCorrente()` ricava l'utente dalla sessione di Spring Security e ogni query filtra per il suo ID.
4. **Come funziona il login admin del catalogo?** `LoginServlet` confronta le credenziali lette da `config.properties` e salva `session.setAttribute("loggedIn", Boolean.TRUE)`. `AdminAuthFilter` controlla questo attributo su ogni richiesta a `/admin/*`; `LogoutServlet` chiama `session.invalidate()`.
5. **Dov'è il pattern MVC?** Nella modifica prodotti dell'area Admin: `ModificaProdottoServlet` (**Controller**) recupera/aggiorna il bean `Prodotto` (**Model**) tramite `ProdottoService` e `JdbcProdottoDao`, e fa `forward` a `modifica-prodotto.jsp` (**View**).
6. **Come sono protette le query SQL?** Tutti gli accessi JDBC usano `PreparedStatement` con parametri posizionali (`?`), prevenendo SQL injection.
7. **Perché due amministratori diversi?** Lo chiede la consegna: `admin` gestisce i prodotti nel servizio Jakarta EE, `admin_utenti` gestisce gli account nel modulo Spring Boot. Non condividono né database né sessione.
8. **Come sono salvate le password?** Come hash BCrypt: non si può risalire alla password, e il salt casuale rende diversi gli hash di due password uguali. Al login Spring confronta la password inserita con l'hash.
9. **Un utente può vedere l'ordine di un altro cambiando l'ID nell'URL?** No: la query cerca per ID ordine **e** ID utente, quindi risponde `404`.
10. **Un utente può diventare admin?** No: registrazione e profilo non accettano il ruolo, e `/api/admin/**` richiede `ROLE_ADMIN` lato server. Nascondere il pulsante "Area Admin" è solo estetica.
11. **Cosa succede se l'admin disabilita un utente già collegato?** La sua sessione viene chiusa: alla richiesta successiva riceve `401` dalle API, oppure torna al login se apre una pagina.
12. **Differenza tra `401` e `403`?** `401`: non so chi sei, fai il login. `403`: so chi sei, ma non hai il permesso.
13. **Cos'è il CSRF e come lo evitate?** È un attacco in cui un altro sito fa partire una richiesta usando la sessione dell'utente collegato, perché il browser allega il cookie da solo. In Spring Boot ogni richiesta che modifica dati deve avere nell'header `X-XSRF-TOKEN` lo stesso token del cookie `XSRF-TOKEN`: un altro sito non può leggerlo, quindi riceve `403`. Il cookie del token non è `HttpOnly` apposta, perché lo deve leggere `common.js`; quello di sessione sì. Nell'area admin del catalogo il token è invece in un campo nascosto dei form.
14. **Cos'è un attacco XSS e come lo evitate?** È codice JavaScript inserito in un dato e poi eseguito dal browser di chi apre la pagina. Si evita trasformando i caratteri speciali prima di stamparli: `<c:out>` nelle JSP, `escapeHtml()` in `common.js`.
