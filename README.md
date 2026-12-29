# shoppingrao.it — Secondo Rilascio WSDA A.A. 2026-27

Piattaforma e-commerce distribuita composta da **due servizi indipendenti** con **database MySQL 8 distinti**, comunicazione esclusiva tramite API XML e architettura stratificata/MVC.

---

## 📁 Struttura del Workspace

```text
shoppingrao/
├── docker-compose.yml              # 2 DB MySQL 8 indipendenti + Tomcat 10.1
├── docker/
│   ├── db-archivio/init.sql        # Schema + seed DB Archivio Prodotti (porta 3307)
│   └── db-carrello/init.sql        # Schema + seed DB Carrello & Ordini (porta 3308)
├── archivio-prodotti-service/      # Servizio 2: Jakarta EE (Servlet + JSP + JDBC)
│   ├── pom.xml
│   └── src/main/                   # <--- DA CONSEGNARE (Servizio 2)
├── carrello-ordini-service/        # Servizio 1: Spring Boot + Spring Data JPA + Front-End
│   ├── pom.xml
│   └── src/main/                   # <--- DA CONSEGNARE (Servizio 1)
└── static/                         # Front-end originale del Primo Rilascio (preservato)
```

---

## 🚀 Avvio dell'intera piattaforma

### 1. Avvio Database MySQL e Tomcat (Servizio 2)
Assicurati che **Docker Desktop** sia aperto, poi dalla root del progetto:

```bash
docker compose up -d
```

Questo avvia:
* **`db-archivio`** (MySQL 8.4 su `localhost:3307`, DB `archivio_prodotti_db`)
* **`db-carrello`** (MySQL 8.4 su `localhost:3308`, DB `carrello_ordini_db`)
* **`tomcat-archivio`** (Tomcat 10.1 su `http://localhost:8081/archivio-prodotti`)

> Se modifichi il codice Java di `archivio-prodotti-service`, ricompila il WAR con:
> ```bash
> cd archivio-prodotti-service && ./mvnw clean package
> ```

### 2. Avvio Servizio 1 (Spring Boot — Carrello, Ordini & Front-End)
In un altro terminale:

```bash
cd carrello-ordini-service
./mvnw spring-boot:run
```

Oppure apri entrambi i progetti in **IntelliJ IDEA** (rilevamento automatico Maven).

---

## 🔗 Endpoint Principali & Credenziali Admin

### Front-End & Servizio 1 (Spring Boot — porta `8080`)
* **Catalogo Prodotti:** `http://localhost:8080/index.html`
* **Carrello:** `http://localhost:8080/carrello.html`
* **Ordini Precedenti:** `http://localhost:8080/ordini.html`
* **API XML Carrello:** `GET/POST/PUT/DELETE http://localhost:8080/api/carrello`
* **API XML Ordini:** `GET http://localhost:8080/api/ordini`, `GET http://localhost:8080/api/ordini/{id}`, `POST http://localhost:8080/api/ordini/checkout`

### Servizio 2 — Archivio Prodotti (Jakarta EE Tomcat — porta `8081`)
* **API Pubblica Prodotti Casuali (XML):** `GET http://localhost:8081/archivio-prodotti/api/prodotti?categoria=elettronica`
* **API Pubblica Singolo Prodotto (XML):** `GET http://localhost:8081/archivio-prodotti/api/prodotti/1`
* **Area Amministrazione (protetta da sessione `loggedIn`):** `http://localhost:8081/archivio-prodotti/admin/login`
  * Credenziali configurate in [`config.properties`](archivio-prodotti-service/src/main/resources/config.properties):
    * **Username:** `admin`
    * **Password:** `wsda2026`

---

## 📦 Modalità di Consegna (Sezione 4.3)
Condividere tramite OneDrive a `marco.lacascia@unipa.it` **esclusivamente le cartelle `src/main`** di entrambi i progetti:
1. `archivio-prodotti-service/src/main`
2. `carrello-ordini-service/src/main`

**NON condividere le intere cartelle dei progetti.**
