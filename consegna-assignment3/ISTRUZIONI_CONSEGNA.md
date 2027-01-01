# Istruzioni per l'avvio e la prova — Terzo e ultimo rilascio WSDA

## 1. Inizializzazione dei database

I due servizi utilizzano due database MySQL 8 separati e indipendenti:
- `archivio_prodotti_db` (Servizio 2 — Jakarta EE, porta `3307` in Docker)
- `carrello_ordini_db` (Servizio 1 — Spring Boot, porta `3308` in Docker)

Requisiti: JDK 17 o superiore, Maven e Docker. I comandi vanno eseguiti dalla cartella che contiene questo file.

### Opzione A — Con Docker Compose (consigliata)
1. Compilare il WAR di `archivio-prodotti-service`:
   ```bash
   mvn -f archivio-prodotti-service/pom.xml package
   ```
2. Avviare database e Tomcat ripartendo da volumi puliti:
   ```bash
   docker compose down -v
   docker compose up -d
   ```
   Gli schemi SQL vengono caricati automaticamente da `docker/db-archivio/init.sql` e `docker/db-carrello/init.sql`.
3. Avviare il modulo Spring Boot:
   ```bash
   mvn -f carrello-ordini-service/pom.xml spring-boot:run
   ```

### Opzione B — Su MySQL locale
1. Creare due database vuoti: `archivio_prodotti_db` e `carrello_ordini_db` (charset `utf8mb4`).
2. Eseguire `docker/db-archivio/init.sql` su `archivio_prodotti_db`.
3. Eseguire `docker/db-carrello/init.sql` su `carrello_ordini_db` (in alternativa `carrello-ordini-service` usa `spring.jpa.hibernate.ddl-auto=update` e crea automaticamente le tabelle mancanti).
4. Sovrascrivere se necessario gli URL/credenziali DB tramite le variabili d'ambiente:
   - Servizio 1: `CARRELLO_DB_URL`, `CARRELLO_DB_USER`, `CARRELLO_DB_PASSWORD`, `ARCHIVIO_SERVICE_URL`
   - Servizio 2: `ARCHIVIO_DB_URL`, `ARCHIVIO_DB_USER`, `ARCHIVIO_DB_PASSWORD`
5. Compilare il WAR come al punto A.1, copiare `archivio-prodotti-service/target/archivio-prodotti.war` nella cartella `webapps` di Tomcat 10.1 in ascolto sulla porta `8081`, quindi avviare il modulo Spring Boot come al punto A.3.

Il database `carrello_ordini_db` parte senza account ospiti né ordini anonimi preesistenti.

---

## 2. Account amministratore di prova (Spring Boot — gestione utenti)

All'avvio di `carrello-ordini-service`, `AdminInitializer` crea automaticamente nel database (con password cifrata **BCrypt**) l'account amministratore di prova se non già presente. Le credenziali sono configurabili tramite variabili d'ambiente (`APP_ADMIN_USERNAME`, `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`, `APP_ADMIN_NOME`) in `carrello-ordini-service/src/main/resources/application.properties`:

- **URL Area Admin Utenti:** `http://localhost:8080/admin.html`
- **Username:** `admin_utenti`
- **Password:** `admin-demo-2026`

Questo account è **distinto** dall'amministratore del servizio catalogo Jakarta EE (`http://localhost:8081/archivio-prodotti/admin/login`, configurato in `archivio-prodotti-service/src/main/resources/config.properties` con username `admin` / password `wsda2026`).
