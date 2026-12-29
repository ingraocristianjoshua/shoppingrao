-- ============================================================================
-- Database 1 MySQL (Servizio Spring Boot: carrello-ordini-service)
-- Completamente indipendente dal database archivio_prodotti_db.
-- Modello predisposto per futura autenticazione e multi-utenza (Rilascio 3).
-- ============================================================================

CREATE TABLE IF NOT EXISTS utenti (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(80)  NOT NULL UNIQUE,
    email           VARCHAR(160) NOT NULL UNIQUE,
    password_hash   VARCHAR(255),
    nome_completo   VARCHAR(160) NOT NULL,
    ruolo           VARCHAR(40)  NOT NULL DEFAULT 'CUSTOMER',
    attivo          BOOLEAN      NOT NULL DEFAULT TRUE,
    data_creazione  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS carrello_elementi (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    utente_id       BIGINT         NOT NULL,
    id_prodotto     BIGINT         NOT NULL,
    nome            VARCHAR(255)   NOT NULL,
    prezzo_unitario DECIMAL(10, 2) NOT NULL CHECK (prezzo_unitario >= 0),
    quantita        INT            NOT NULL CHECK (quantita >= 1),
    immagine        VARCHAR(255)   NOT NULL,
    data_aggiunta   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_carrello_utente_prodotto UNIQUE (utente_id, id_prodotto),
    CONSTRAINT fk_carrello_utente FOREIGN KEY (utente_id) REFERENCES utenti(id) ON DELETE CASCADE,
    INDEX idx_carrello_utente (utente_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ordini (
    id                 BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    utente_id          BIGINT         NOT NULL,
    data_ordine        DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    stato              VARCHAR(40)    NOT NULL DEFAULT 'CONFERMATO',
    totale_complessivo DECIMAL(10, 2) NOT NULL CHECK (totale_complessivo >= 0),
    note               VARCHAR(500),
    CONSTRAINT fk_ordini_utente FOREIGN KEY (utente_id) REFERENCES utenti(id) ON DELETE RESTRICT,
    INDEX idx_ordini_utente_data (utente_id, data_ordine DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ordine_elementi (
    id              BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    ordine_id       BIGINT         NOT NULL,
    id_prodotto     BIGINT         NOT NULL,
    nome            VARCHAR(255)   NOT NULL,
    prezzo_unitario DECIMAL(10, 2) NOT NULL CHECK (prezzo_unitario >= 0),
    quantita        INT            NOT NULL CHECK (quantita >= 1),
    immagine        VARCHAR(255)   NOT NULL,
    CONSTRAINT fk_ordine_elementi_ordine FOREIGN KEY (ordine_id) REFERENCES ordini(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Utente guest predefinito in attesa del supporto login/multi-utenza nel Rilascio 3
INSERT IGNORE INTO utenti (id, username, email, password_hash, nome_completo, ruolo, attivo)
VALUES (1, 'guest', 'guest@shoppingrao.it', NULL, 'Cliente Ospite', 'GUEST', TRUE);

-- Carrello iniziale coerente con carrello.xml del Primo Rilascio
INSERT IGNORE INTO carrello_elementi (utente_id, id_prodotto, nome, prezzo_unitario, quantita, immagine)
VALUES
(1, 1, 'iPhone 16 Pro Max', 1489.00, 1, 'immagini/smartphone.png'),
(1, 2, 'AirPods Max Wireless', 579.00, 1, 'immagini/cuffie.png');

-- Ordini storici di esempio per testare subito la pagina "Ordini Precedenti"
INSERT IGNORE INTO ordini (id, utente_id, data_ordine, stato, totale_complessivo, note)
VALUES
(1, 1, NOW() - INTERVAL 5 DAY, 'CONFERMATO', 77.50, 'Ordine storico #1'),
(2, 1, NOW() - INTERVAL 2 DAY, 'CONFERMATO', 539.99, 'Ordine storico #2');

INSERT IGNORE INTO ordine_elementi (ordine_id, id_prodotto, nome, prezzo_unitario, quantita, immagine)
VALUES
(1, 101, 'Clean Code: Guida per artigiani del software', 42.50, 1, 'immagini/libro_cleancode.png'),
(1, 102, 'Il Signore degli Anelli', 35.00, 1, 'immagini/libro_signoreanelli.png'),
(2, 201, 'The North Face Piumino 1996 Retro Nuptse', 350.00, 1, 'immagini/giacca.png'),
(2, 205, 'Nike Air Jordan 1 Retro High OG', 189.99, 1, 'immagini/sneakers.png');

ALTER TABLE utenti AUTO_INCREMENT = 2;
ALTER TABLE ordini AUTO_INCREMENT = 3;
