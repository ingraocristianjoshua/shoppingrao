-- ============================================================================
-- Database 1 MySQL (Servizio Spring Boot: carrello-ordini-service)
-- Completamente indipendente dal database archivio_prodotti_db.
-- Rilascio 3: multi-utenza, carrelli e ordini personali.
-- ============================================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS utenti (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(80)  NOT NULL UNIQUE,
    email           VARCHAR(160) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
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
