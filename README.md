# shoppingrao.it — Terzo e ultimo rilascio WSDA A.A. 2026-27

Piattaforma e-commerce multi-utente distribuita composta da **due servizi indipendenti** con **database MySQL 8 distinti**:
- **Servizio 1 (`carrello-ordini-service` — Spring Boot + Spring Security + Spring Data JPA):** gestione utenti (registrazione, login/logout, profilo, amministrazione), carrello e storico ordini personali (API XML), e front-end.
- **Servizio 2 (`archivio-prodotti-service` — Jakarta EE Servlet + JSP + JDBC):** gestione catalogo prodotti (API XML pubblica e area admin separata).

---

## 📁 Struttura del Workspace

```text
shoppingrao/
├── docker-compose.yml              # 2 DB MySQL 8 indipendenti + Tomcat 10.1
├── docker/
│   ├── db-archivio/init.sql        # Schema + seed DB Archivio Prodotti (porta 3307)
│   └── db-carrello/init.sql        # Schema DB Carrello, Ordini e Utenti (porta 3308)
├── archivio-prodotti-service/      # Servizio 2: Jakarta EE (Servlet + JSP + JDBC)
│   ├── pom.xml
│   └── src/main/
├── carrello-ordini-service/        # Servizio 1: Spring Boot + Spring Security + JPA
│   ├── pom.xml
│   └── src/main/
├── consegna-assignment3/           # Pacchetto pulito pronto per OneDrive (src/main + pom.xml + script DB + istruzioni)
└── static/                         # Front-end originale del Primo Rilascio (preservato)
```

---

## 🚀 Avvio dell'intera piattaforma

### 1. Build del WAR del Servizio 2 (Archivio Prodotti)
Necessario prima del primo avvio con Docker Compose o dopo modifiche a `archivio-prodotti-service`:

```bash
cd archivio-prodotti-service && ./mvnw test package
```

### 2. Avvio Database MySQL e Tomcat (Servizio 2)
Assicurati che **Docker Desktop** sia aperto, poi dalla root del progetto:

```bash
docker compose down -v
docker compose up -d
```

Questo avvia:
* **`db-archivio`** (MySQL 8.4 su `localhost:3307`, DB `archivio_prodotti_db`)
* **`db-carrello`** (MySQL 8.4 su `localhost:3308`, DB `carrello_ordini_db`)
* **`tomcat-archivio`** (Tomcat 10.1 su `http://localhost:8081/archivio-prodotti`)

### 3. Avvio Servizio 1 (Spring Boot — Utenti, Carrello, Ordini & Front-End)
In un altro terminale:

```bash
cd carrello-ordini-service
./mvnw spring-boot:run
```

---

## 🔗 Endpoint Principali & Credenziali Admin (distinte)

### Servizio 1 (Spring Boot — porta `8080`)
* **Catalogo Prodotti (pubblico):** `http://localhost:8080/index.html`
* **Accesso / Registrazione:** `http://localhost:8080/login.html`, `http://localhost:8080/register.html`
* **Profilo personale (autenticato):** `http://localhost:8080/profilo.html`
* **Carrello (autenticato):** `http://localhost:8080/carrello.html`
* **Ordini Precedenti (autenticato):** `http://localhost:8080/ordini.html`
* **Area Amministrazione Utenti (solo `ROLE_ADMIN`):** `http://localhost:8080/admin.html`
  * Credenziali di prova predefinite (sovrascrivibili via `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD` in [`application.properties`](carrello-ordini-service/src/main/resources/application.properties)):
    * **Username:** `admin_utenti`
    * **Password:** `admin-demo-2026`
* **API REST:**
  * Auth (JSON): `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`
  * Profilo (JSON, autenticato): `GET/PUT /api/profilo`
  * Admin Utenti (JSON, `ROLE_ADMIN`): `GET /api/admin/utenti`, `PATCH /api/admin/utenti/{id}/disabilita`, `PATCH /api/admin/utenti/{id}/abilita`, `DELETE /api/admin/utenti/{id}`
  * Carrello (XML, autenticato): `GET/POST/PUT/DELETE /api/carrello`
  * Ordini (XML, autenticato): `GET /api/ordini`, `GET /api/ordini/{id}`, `POST /api/ordini/checkout`

### Servizio 2 — Archivio Prodotti (Jakarta EE Tomcat — porta `8081`)
* **API Pubblica Prodotti (XML):** `GET http://localhost:8081/archivio-prodotti/api/prodotti` (opzionali `?categoria=...` e `?limit=N`)
* **API Pubblica Singolo Prodotto (XML):** `GET http://localhost:8081/archivio-prodotti/api/prodotti/1`
* **Area Amministrazione Catalogo (distinta da quella Spring Boot):** `http://localhost:8081/archivio-prodotti/admin/login`
  * Credenziali configurate in [`config.properties`](archivio-prodotti-service/src/main/resources/config.properties): `admin` / `wsda2026`.
