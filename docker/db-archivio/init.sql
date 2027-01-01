-- ============================================================================
-- Database 2 MySQL (Servizio Jakarta EE: archivio-prodotti-service)
-- Completamente indipendente dal database carrello/ordini.
-- ============================================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

CREATE TABLE IF NOT EXISTS prodotti (
    id                 BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    categoria          VARCHAR(50)    NOT NULL,
    nome               VARCHAR(255)   NOT NULL,
    descrizione        TEXT           NOT NULL,
    prezzo             DECIMAL(10, 2) NOT NULL CHECK (prezzo >= 0),
    marca              VARCHAR(120)   NOT NULL,
    immagine           VARCHAR(255)   NOT NULL,
    disponibilita      VARCHAR(60)    NOT NULL,
    -- Campi aggiuntivi non esportati nelle risposte XML (predisposizione futura)
    sku                VARCHAR(64)    UNIQUE,
    quantita_stock     INT            NOT NULL DEFAULT 10 CHECK (quantita_stock >= 0),
    attivo             BOOLEAN        NOT NULL DEFAULT TRUE,
    note_interne       TEXT,
    data_creazione     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_aggiornamento DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_prodotti_categoria_attivo (categoria, attivo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Popolamento iniziale: i cataloghi XML del Primo Rilascio più 4 prodotti aggiuntivi per categoria
INSERT IGNORE INTO prodotti (id, categoria, nome, descrizione, prezzo, marca, immagine, disponibilita, sku, quantita_stock, attivo, note_interne) VALUES
-- Elettronica (ID 1-10)
(1, 'elettronica', 'iPhone 16 Pro Max', 'Display Super Retina XDR OLED da 6.9 pollici con ProMotion 120Hz, chip A18 Pro, telaio in titanio grado 5, Controllo Fotocamera e fotocamera Fusion da 48 MP con teleobiettivo 5x.', 1489.00, 'Apple', 'immagini/smartphone.png', 'Disponibile', 'EL-APL-001', 25, TRUE, 'Top seller Q4 - magazzino A1'),
(2, 'elettronica', 'AirPods Max Wireless', 'Cuffie circumaurali wireless ad alta fedeltà con cancellazione attiva del rumore pro, modalità Trasparenza, audio spaziale personalizzato e ricarica tramite porta USB-C.', 579.00, 'Apple', 'immagini/cuffie.png', 'Disponibile', 'EL-APL-002', 18, TRUE, 'Fornitura USB-C nuova revisione'),
(3, 'elettronica', 'Apple Watch Ultra 2', 'Cassa in titanio aerospaziale da 49 mm, schermo Retina fino a 3000 nit, GPS a doppia frequenza ad altissima precisione e autonomia prolungata fino a 72 ore.', 909.00, 'Apple', 'immagini/smartwatch.png', 'Disponibile', 'EL-APL-003', 12, TRUE, 'Cinturino Alpine Loop incluso'),
(4, 'elettronica', 'MacBook Pro 16" M4 Max', 'Portatile professionale con schermo Liquid Retina XDR da 16.2 pollici, chip M4 Max con CPU 16-core e GPU 40-core, 36 GB di memoria unificata e SSD da 1 TB.', 2999.00, 'Apple', 'immagini/laptop.png', 'Disponibile', 'EL-APL-004', 7, TRUE, 'Layout tastiera IT'),
(5, 'elettronica', 'iPad Pro 13" M4', 'Tablet sottilissimo da soli 5.1 mm con chip M4 di nuova generazione, spettacolare display Ultra Retina XDR Tandem OLED e supporto Apple Pencil Pro.', 1569.00, 'Apple', 'immagini/tablet.png', 'In esaurimento', 'EL-APL-005', 3, TRUE, 'Riordino fornitore previsto a breve'),
(6, 'elettronica', 'HomePod 2a Generazione', 'Altoparlante domestico smart wireless ad alta fedeltà con audio computazionale avanzato, bassi ricchi e profondi e supporto Audio Spaziale con Dolby Atmos.', 349.00, 'Apple', 'immagini/speaker.png', 'Disponibile', 'EL-APL-006', 14, TRUE, 'Colore Mezzanotte'),
(7, 'elettronica', 'Dell UltraSharp 27 Monitor 4K', 'Monitor da 27 pollici con risoluzione 4K UHD, pannello IPS Black dai neri profondi, base regolabile in altezza e hub USB-C per collegare e ricaricare il portatile con un solo cavo.', 549.00, 'Dell', 'immagini/monitor.png', 'Disponibile', 'EL-DLL-007', 11, TRUE, 'Base regolabile inclusa'),
(8, 'elettronica', 'Logitech MX Keys S Tastiera Wireless', 'Tastiera wireless a basso profilo con tasti retroilluminati, connessione Bluetooth fino a tre dispositivi e batteria ricaricabile tramite USB-C.', 119.00, 'Logitech', 'immagini/tastiera.png', 'Disponibile', 'EL-LGT-008', 26, TRUE, 'Layout tastiera IT'),
(9, 'elettronica', 'Magic Mouse', 'Mouse wireless ricaricabile con superficie Multi-Touch per scorrere e passare da una pagina all''altra con un gesto, connessione Bluetooth e design ambidestro.', 85.00, 'Apple', 'immagini/mouse.png', 'Disponibile', 'EL-APL-009', 30, TRUE, 'Colore Bianco'),
(10, 'elettronica', 'Kindle Paperwhite', 'Lettore di eBook impermeabile con schermo antiriflesso, luce frontale con tonalità regolabile e autonomia di diverse settimane con una sola ricarica.', 169.99, 'Amazon', 'immagini/ereader.png', 'In esaurimento', 'EL-AMZ-010', 4, TRUE, 'Riordino in corso'),

-- Libri (ID 101-110)
(101, 'libri', 'Clean Code: Guida per artigiani del software', 'Il manuale fondamentale di Robert C. Martin su come scrivere codice leggibile, elegante, testabile e manutenibile nel tempo.', 42.50, 'Pearson', 'immagini/libro_cleancode.png', 'Disponibile', 'LB-PRS-101', 40, TRUE, 'Consigliato corsi ingegneria software'),
(102, 'libri', 'Il Signore degli Anelli', 'La monumentale opera fantasy di J.R.R. Tolkien raccolta in un unico volume illustrato con mappe dettagliate della Terra di Mezzo.', 35.00, 'Bompiani', 'immagini/libro_signoreanelli.png', 'Disponibile', 'LB-BMP-102', 22, TRUE, 'Edizione rilegata illustrata'),
(103, 'libri', '1984', 'Il capolavoro distopico di George Orwell sul Grande Fratello, la psicopolizia e la manipolazione sistematica della verità e del linguaggio.', 12.90, 'Mondadori', 'immagini/libro_1984.png', 'Disponibile', 'LB-MND-103', 55, TRUE, 'Collana Oscar Moderni'),
(104, 'libri', 'Design Patterns: Elementi per il riuso di software', 'Il celebre testo della Gang of Four che cataloga e descrive le soluzioni architetturali più collaudate nell''ingegneria del software orientata agli oggetti.', 49.90, 'Addison-Wesley', 'immagini/libro_designpatterns.png', 'Disponibile', 'LB-ADW-104', 19, TRUE, 'Ristampa italiana'),
(105, 'libri', 'Sapiens: Da animali a dei', 'Un saggio travolgente di Yuval Noah Harari che ripercorre l''intera storia dell''umanità, dalle prime specie umane fino alle sfide del XXI secolo.', 18.00, 'Bompiani', 'immagini/libro_sapiens.png', 'Disponibile', 'LB-BMP-105', 31, TRUE, 'Bestseller saggistica'),
(106, 'libri', 'Il Piccolo Principe', 'Il celebre racconto poetico di Antoine de Saint-Exupéry sull''amicizia, la sensibilità e la capacità di vedere l''essenziale con il cuore.', 9.50, 'Bompiani', 'immagini/libro_piccoloprincipe.png', 'In esaurimento', 'LB-BMP-106', 4, TRUE, 'Edizione tascabile'),
(107, 'libri', 'Il nome della rosa', 'Il romanzo di Umberto Eco in cui Guglielmo da Baskerville indaga su una serie di morti misteriose in un''abbazia benedettina del 1327.', 15.00, 'Bompiani', 'immagini/libro_nomedellarosa.png', 'Disponibile', 'LB-BMP-107', 27, TRUE, 'Narrativa italiana'),
(108, 'libri', 'L''arte del Refactoring', 'Il testo di riferimento di Martin Fowler sulle tecniche per ristrutturare il codice a piccoli passi, migliorandone il design senza alterarne il comportamento.', 45.00, 'Apogeo', 'immagini/libro_refactoring.png', 'Disponibile', 'LB-APG-108', 16, TRUE, 'Consigliato corsi ingegneria software'),
(109, 'libri', 'Orgoglio e pregiudizio', 'Il classico di Jane Austen che racconta, con ironia e finezza, l''incontro tra Elizabeth Bennet e il signor Darcy nell''Inghilterra di inizio Ottocento.', 11.50, 'Mondadori', 'immagini/libro_orgogliopregiudizio.png', 'Disponibile', 'LB-MND-109', 33, TRUE, 'Classici'),
(110, 'libri', 'Fahrenheit 451', 'Il romanzo distopico di Ray Bradbury ambientato in un futuro in cui i libri sono proibiti e il compito dei pompieri è bruciarli.', 14.00, 'Mondadori', 'immagini/libro_fahrenheit451.png', 'In esaurimento', 'LB-MND-110', 5, TRUE, 'Fantascienza'),

-- Abbigliamento (ID 201-210)
(201, 'abbigliamento', 'The North Face Piumino 1996 Retro Nuptse', 'Iconica giacca termica imbottita in piumino d''oca 700 con finitura idrorepellente DWR durevole, cappuccio ripiegabile nel colletto e chiusura a zip integrale.', 350.00, 'The North Face', 'immagini/giacca.png', 'Disponibile', 'AB-TNF-201', 15, TRUE, 'Stagione Autunno/Inverno'),
(202, 'abbigliamento', 'Patagonia P-6 Logo Responsibili-Tee', 'T-shirt classica a maniche corte realizzata al 100% con tessuti riciclati da scarti tessili e bottiglie, stampa serigrafica con inchiostri privi di PVC e ftalati.', 45.00, 'Patagonia', 'immagini/tshirt.png', 'Disponibile', 'AB-PTG-202', 42, TRUE, 'Certificazione Fair Trade'),
(203, 'abbigliamento', 'Levi''s 501 Original Fit Jeans', 'Il leggendario jeans dal taglio dritto d''ispirazione vintage con classica chiusura a bottoni sul davanti, denim rigido 100% cotone resistente e cinque tasche.', 110.00, 'Levi''s', 'immagini/jeans.png', 'Disponibile', 'AB-LVS-203', 28, TRUE, 'Lavaggio Stonewash'),
(204, 'abbigliamento', 'Champion Reverse Weave Classic Hoodie', 'Felpa premium pesante in cotone a trama orizzontale antirisucchio, tasca frontale a marsupio, polsini elasticizzati e logo ''C'' ricamato sulla manica sinistra.', 85.00, 'Champion', 'immagini/felpa.png', 'Disponibile', 'AB-CMP-204', 20, TRUE, 'Grammatura 430 gsm'),
(205, 'abbigliamento', 'Nike Air Jordan 1 Retro High OG', 'L''iconica sneaker da basket in pregiata pelle pieno fiore con ammortizzazione Nike Air nell''intersuola, suola in gomma piena con punto di torsione e dettagli rétro.', 189.99, 'Nike', 'immagini/sneakers.png', 'In esaurimento', 'AB-NKE-205', 2, TRUE, 'Edizione limitata'),
(206, 'abbigliamento', 'Ralph Lauren Camicia Oxford Custom Slim Fit', 'Raffinata camicia a maniche lunghe in puro cotone Oxford traspirante con colletto button-down, carrè posteriore con piega a cannone ed esclusivo pony multicolore ricamato.', 149.00, 'Ralph Lauren', 'immagini/camicia.png', 'Disponibile', 'AB-RLP-206', 17, TRUE, 'Colore Azzurro Cielo'),
(207, 'abbigliamento', 'Lacoste Polo L.12.12 Classic Fit', 'Polo a maniche corte in morbido piqué di cotone traspirante, con colletto a costine, abbottonatura a due bottoni in madreperla e vestibilità classica.', 110.00, 'Lacoste', 'immagini/polo.png', 'Disponibile', 'AB-LCS-207', 24, TRUE, 'Colore Verde'),
(208, 'abbigliamento', 'Carhartt WIP Acrylic Watch Hat', 'Berretto a coste in maglia elasticizzata, caldo e resistente, con ampio risvolto regolabile e vestibilità unisex in taglia unica.', 25.00, 'Carhartt WIP', 'immagini/berretto.png', 'Disponibile', 'AB-CRH-208', 48, TRUE, 'Taglia unica'),
(209, 'abbigliamento', 'Ray-Ban Original Wayfarer', 'Occhiali da sole dalla montatura iconica in acetato nero con lenti verdi e protezione UV, completi di custodia.', 165.00, 'Ray-Ban', 'immagini/occhiali.png', 'Disponibile', 'AB-RBN-209', 13, TRUE, 'Custodia inclusa'),
(210, 'abbigliamento', 'Eastpak Padded Pak''r Zaino', 'Zaino da 24 litri in tessuto resistente con ampio scomparto principale, tasca frontale con zip, schienale imbottito e spallacci regolabili.', 60.00, 'Eastpak', 'immagini/zaino.png', 'In esaurimento', 'AB-EPK-210', 5, TRUE, 'Colore Blu');

ALTER TABLE prodotti AUTO_INCREMENT = 301;
