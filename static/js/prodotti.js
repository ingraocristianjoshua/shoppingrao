/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Realizzazione del front-end di una piattaforma di e-commerce
 * File: js/prodotti.js
 * Descrizione: Logica della pagina principale del catalogo prodotti.
 *              Gestione richieste AJAX con jQuery per la lettura dei file XML,
 *              estrazione dati, filtraggio per parole chiave in tempo reale,
 *              ordinamento lato client, finestra modale e simulazione carrello.
 * ==============================================================================
 */

// Array globale che memorizza gli oggetti prodotto della categoria attualmente caricata
var prodottiCorrenti = [];

/**
 * Inizializzazione al caricamento completo del DOM
 */
$(document).ready(function () {
  inizializzaEventi();
  inizializzaContatoreCarrello();
});

/**
 * Registrazione degli event listener per l'interfaccia utente
 * (Responsabilità specifica: gestione degli eventi UI)
 */
function inizializzaEventi() {
  // Requisito Sezione 3.2: Selezione della categoria
  // 1. rilevare l'evento di modifica della selezione
  $('#categoria-select').on('change', function () {
    var valoreSelezionato = $(this).val();
    if (!valoreSelezionato) return;

    // 2. determinare il nome del file XML corrispondente
    var fileXml = determinaFileXml(valoreSelezionato);

    // 3 - 6. effettuare richiesta AJAX, leggere XML, estrarre dati e visualizzare
    caricaProdottiCategoria(fileXml);
  });

  // Requisito Sezione 3.5: Ricerca dei prodotti mentre l'utente digita (evento input)
  $('#campo-ricerca').on('input', function () {
    applicaFiltriEOrdinamento();
  });

  // Requisito Sezione 3.6: Ordinamento dei prodotti lato client
  $('#ordinamento-select').on('change', function () {
    applicaFiltriEOrdinamento();
  });

  // Requisito Sezione 3.7: Chiusura della modale
  // - cliccando sul pulsante di chiusura [X] o sul pulsante "Chiudi" nel footer
  $(document).on('click', '#btn-chiudi-modale, #modal-btn-close-footer', function (e) {
    e.preventDefault();
    chiudiModaleDettagli();
  });

  // - cliccando eventualmente sull'area esterna alla finestra (backdrop)
  $('#modale-dettagli').on('click', function (e) {
    if (e.target === this) {
      chiudiModaleDettagli();
    }
  });

  // - premendo il tasto Esc
  $(document).on('keydown', function (e) {
    if (e.key === 'Escape' || e.keyCode === 27) {
      chiudiModaleDettagli();
    }
  });
}

/**
 * Determina il percorso del file XML corrispondente alla categoria selezionata.
 * Requisito: Sezione 3.2 - Passo 2: "determinare il nome del file XML corrispondente"
 * @param {string} categoriaVal Valore selezionato nel menu a discesa
 * @returns {string} Percorso del file XML relativo
 */
function determinaFileXml(categoriaVal) {
  // Mappatura esplicita richiesta dalla tabella Sezione 3.2:
  // Categoria "Elettronica"    -> xml/elettronica.xml
  // Categoria "Libri"          -> xml/libri.xml
  // Categoria "Abbigliamento"  -> xml/abbigliamento.xml
  var val = String(categoriaVal || '').toLowerCase().trim();
  var mappa = {
    'elettronica': 'xml/elettronica.xml',
    'libri': 'xml/libri.xml',
    'abbigliamento': 'xml/abbigliamento.xml',
    'elettronica.xml': 'xml/elettronica.xml',
    'libri.xml': 'xml/libri.xml',
    'abbigliamento.xml': 'xml/abbigliamento.xml',
    'xml/elettronica.xml': 'xml/elettronica.xml',
    'xml/libri.xml': 'xml/libri.xml',
    'xml/abbigliamento.xml': 'xml/abbigliamento.xml'
  };

  if (mappa[val]) {
    return mappa[val];
  }
  if (val.indexOf('xml/') === 0) {
    return val;
  }
  return 'xml/' + val + (val.endsWith('.xml') ? '' : '.xml');
}

/**
 * Effettua la richiesta AJAX con jQuery verso il file XML della categoria.
 * Requisiti: Sezione 3.2 - Passi 3, 4, 5, 6
 * @param {string} fileXml Percorso del file XML da caricare
 */
function caricaProdottiCategoria(fileXml) {
  // Reset del campo di ricerca al cambio categoria
  $('#campo-ricerca').val('');

  // Indicatore visivo di caricamento
  $('#griglia-prodotti').html(
    '<div class="message-box" style="grid-column: 1 / -1;">' +
    '  <p>Caricamento prodotti in corso tramite AJAX...</p>' +
    '</div>'
  );
  $('#nessun-risultato').hide();

  // 3. effettuare una richiesta AJAX (utilizzando jQuery)
  $.ajax({
    type: 'GET',
    url: fileXml,
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      // 4. leggere il contenuto del file XML
      // 5. estrarre i dati dei prodotti
      prodottiCorrenti = estraiDatiDaXml(xmlDoc);

      // Aggiorna indicatore categoria attiva
      var nomeCategoria = $('#categoria-select option:selected').text();
      $('#categoria-attiva-badge').text(nomeCategoria);

      // 6. visualizzare i prodotti nella pagina (applicando ordinamento iniziale)
      applicaFiltriEOrdinamento();
    },
    error: function (xhr, status, error) {
      console.error('Errore durante la richiesta AJAX:', status, error);
      $('#griglia-prodotti').html(
        '<div class="message-box" style="grid-column: 1 / -1;">' +
        '  <svg class="msg-icon-svg" viewBox="0 0 24 24" aria-hidden="true">' +
        '    <circle cx="12" cy="12" r="10"></circle>' +
        '    <line x1="12" y1="8" x2="12" y2="12"></line>' +
        '    <line x1="12" y1="16" x2="12.01" y2="16"></line>' +
        '  </svg>' +
        '  <h3>Errore nel caricamento del file XML</h3>' +
        '  <p>Impossibile leggere il file <code>' + escapeHtml(fileXml) + '</code>. ' +
        'Assicurati che l\'applicazione sia eseguita tramite un server web locale (protocollo HTTP).</p>' +
        '</div>'
      );
    }
  });
}

/**
 * Estrae i dati dei prodotti dal documento XML parsato.
 * Requisito Sezione 3.3
 * (Responsabilità specifica: parsing del documento XML)
 * @param {XMLDocument} xmlDoc
 * @returns {Array<Object>} Lista di prodotti
 */
function estraiDatiDaXml(xmlDoc) {
  var listaProdotti = [];

  $(xmlDoc).find('prodotto').each(function () {
    var $p = $(this);
    var item = {
      id: $p.find('id').text().trim(),
      nome: $p.find('nome').text().trim(),
      descrizione: $p.find('descrizione').text().trim(),
      prezzo: parseFloat($p.find('prezzo').text().trim()),
      marca: $p.find('marca').text().trim(),
      immagine: $p.find('immagine').text().trim(),
      disponibilita: $p.find('disponibilita').text().trim()
    };
    listaProdotti.push(item);
  });

  return listaProdotti;
}

/**
 * Applica congiuntamente il filtro di ricerca e l'ordinamento.
 * L'ordinamento e il filtraggio avvengono interamente sul lato client
 * SENZA effettuare nuove richieste AJAX.
 * Requisiti: Sezioni 3.5 e 3.6
 */
function applicaFiltriEOrdinamento() {
  if (!prodottiCorrenti || prodottiCorrenti.length === 0) {
    return;
  }

  var query = $('#campo-ricerca').val().toLowerCase().trim();
  var criterio = $('#ordinamento-select').val();

  // 1. Filtraggio per parole chiave (considera nome, descrizione, marca)
  // Requisito Sezione 3.5:
  // - ignorare la differenza tra maiuscole e minuscole
  // - aggiornare l'elenco dei prodotti senza ricaricare la pagina
  // - agire sui prodotti della categoria attualmente selezionata
  var filtrati = prodottiCorrenti.filter(function (p) {
    if (!query) return true;

    // Concatena i dati del prodotto per la ricerca testuale
    var testoCompleto = (p.nome + ' ' + p.descrizione + ' ' + p.marca).toLowerCase();
    
    // Supporta ricerca su singola parola (es. "wireless") o più parole chiave
    var paroleChiave = query.split(/\s+/).filter(Boolean);
    return paroleChiave.every(function (parola) {
      return testoCompleto.indexOf(parola) !== -1;
    });
  });

  // 2. Ordinamento sul lato client in JavaScript (senza nuova richiesta AJAX)
  // Requisito Sezione 3.6:
  // - prezzo crescente
  // - prezzo decrescente
  // - nome alfabetico crescente
  // - nome alfabetico decrescente
  filtrati.sort(function (a, b) {
    switch (criterio) {
      case 'prezzo-crescente':
        return a.prezzo - b.prezzo;
      case 'prezzo-decrescente':
        return b.prezzo - a.prezzo;
      case 'nome-crescente':
        return a.nome.localeCompare(b.nome, 'it', { sensitivity: 'base' });
      case 'nome-decrescente':
        return b.nome.localeCompare(a.nome, 'it', { sensitivity: 'base' });
      default:
        return 0;
    }
  });

  // 3. Visualizzazione nel DOM
  visualizzaProdotti(filtrati);
}

/**
 * Esegue il rendering dei prodotti nella griglia della pagina.
 * Requisito: Sezione 3.4
 * @param {Array<Object>} prodotti Lista dei prodotti da visualizzare
 */
function visualizzaProdotti(prodotti) {
  var $griglia = $('#griglia-prodotti');
  $griglia.empty();

  // Aggiorna contatore informativo
  $('#contatore-prodotti').text(prodotti.length + ' prodotti visualizzati');

  // Requisito Sezione 3.5: mostrare un messaggio se nessun prodotto corrisponde alla ricerca
  if (prodotti.length === 0) {
    $('#nessun-risultato').show();
    return;
  }

  $('#nessun-risultato').hide();

  // Genera ogni scheda prodotto
  $.each(prodotti, function (index, prodotto) {
    var cardHtml = creaCardProdotto(prodotto);
    $griglia.append(cardHtml);
  });
}

/**
 * Genera il markup HTML di una scheda prodotto uniforme.
 * Requisito Sezione 3.4:
 * "Per ogni prodotto dovrà essere generata una scheda contenente almeno:
 *  • immagine;
 *  • nome del prodotto;
 *  • marca;
 *  • descrizione breve;
 *  • prezzo;
 *  • disponibilità;
 *  • pulsante per aggiungere il prodotto al carrello."
 * E Sezione 3.7:
 * "Cliccando sul nome, sull'immagine o sul pulsante 'Visualizza dettagli'
 *  di un prodotto, dovrà essere mostrata una finestra modale."
 * 
 * @param {Object} p Oggetto prodotto
 * @returns {string} Codice HTML della scheda
 */
function creaCardProdotto(p) {
  var badgeClass = 'badge-disponibile';
  var dispLower = p.disponibilita.toLowerCase();
  if (dispLower.indexOf('esaurimento') !== -1) {
    badgeClass = 'badge-esaurimento';
  } else if (dispLower.indexOf('non') !== -1) {
    badgeClass = 'badge-nondisponibile';
  }

  var prezzoFormattato = p.prezzo.toFixed(2) + ' €';

  return (
    '<article class="product-card" data-id="' + p.id + '">' +
    '  <div class="card-image-box" onclick="apriModaleDettagli(\'' + p.id + '\')" title="Clicca per visualizzare i dettagli">' +
    '    <img src="' + p.immagine + '" alt="' + escapeHtml(p.nome) + '" class="card-image" loading="lazy">' +
    '    <span class="badge-availability ' + badgeClass + '">' + escapeHtml(p.disponibilita) + '</span>' +
    '  </div>' +
    '  <div class="card-body">' +
    '    <span class="card-brand">' + escapeHtml(p.marca) + '</span>' +
    '    <h3 class="card-title" onclick="apriModaleDettagli(\'' + p.id + '\')" title="Clicca per visualizzare i dettagli">' + escapeHtml(p.nome) + '</h3>' +
    '    <p class="card-desc">' + escapeHtml(p.descrizione) + '</p>' +
    '    <div class="card-price-row">' +
    '      <span class="card-price-label">Prezzo</span>' +
    '      <span class="card-price-value">' + prezzoFormattato + '</span>' +
    '    </div>' +
    '    <div class="card-actions">' +
    '      <button type="button" class="btn btn-secondary" onclick="apriModaleDettagli(\'' + p.id + '\')">' +
    '        Visualizza dettagli' +
    '      </button>' +
    '      <button type="button" class="btn btn-primary" onclick="aggiungiAlCarrello(\'' + p.id + '\', \'' + escapeQuotes(p.nome) + '\')">' +
    '        Aggiungi al carrello' +
    '      </button>' +
    '    </div>' +
    '  </div>' +
    '</article>'
  );
}

/**
 * Apre la modale dei dettagli e la popola dinamicamente con i dati del prodotto selezionato.
 * Requisito: Sezione 3.7
 * @param {string|number} idProdotto ID univoco del prodotto
 */
function apriModaleDettagli(idProdotto) {
  var prodotto = prodottiCorrenti.find(function (p) {
    return String(p.id) === String(idProdotto);
  });

  if (!prodotto) {
    console.warn('Prodotto non trovato:', idProdotto);
    return;
  }

  // Popolamento dinamico dei dati nella finestra modale
  $('#modal-img').attr('src', prodotto.immagine).attr('alt', prodotto.nome);
  $('#modal-nome').text(prodotto.nome);
  $('#modal-id').text('ID Prodotto: #' + prodotto.id);
  $('#modal-marca').text(prodotto.marca);
  $('#modal-desc').text(prodotto.descrizione);
  $('#modal-prezzo').text(prodotto.prezzo.toFixed(2) + ' €');

  var $badge = $('#modal-disponibilita');
  $badge.text(prodotto.disponibilita);
  $badge.removeClass('badge-disponibile badge-esaurimento badge-nondisponibile');
  var dispLower = prodotto.disponibilita.toLowerCase();
  if (dispLower.indexOf('esaurimento') !== -1) {
    $badge.addClass('badge-esaurimento');
  } else if (dispLower.indexOf('non') !== -1) {
    $badge.addClass('badge-nondisponibile');
  } else {
    $badge.addClass('badge-disponibile');
  }

  // Configura pulsante "Aggiungi al carrello" all'interno della modale
  $('#modal-btn-add')
    .off('click')
    .on('click', function () {
      aggiungiAlCarrello(prodotto.id, prodotto.nome);
    });

  // Mostra la finestra modale con animazione CSS transition
  var $modal = $('#modale-dettagli');
  $modal.css('display', 'flex');
  setTimeout(function () {
    $modal.addClass('active');
  }, 10);
}

/**
 * Nasconde e chiude la finestra modale dei dettagli.
 * Requisito: Sezione 3.7
 */
function chiudiModaleDettagli() {
  var $modal = $('#modale-dettagli');
  $modal.removeClass('active');
  // Attende la fine della CSS transition (250ms, da style.css) prima di nascondere
  setTimeout(function () {
    if (!$modal.hasClass('active')) {
      $modal.css('display', 'none');
    }
  }, 260);
}

/**
 * Simula l'aggiunta di un prodotto al carrello tramite alert().
 * Requisito Sezione 3.8:
 * "Al click sul pulsante dovrà essere mostrato un messaggio mediante alert().
 *  Il messaggio dovrà contenere il nome e l'id del prodotto selezionato.
 *  Il codice dovrà essere organizzato in modo tale che, in una versione futura,
 *  l'istruzione alert() possa essere sostituita da una richiesta AJAX verso un backend."
 * 
 * @param {string|number} id ID del prodotto selezionato
 * @param {string} nome Nome del prodotto selezionato
 */
function aggiungiAlCarrello(id, nome) {
  // Aggiornamento reattivo del contatore nel carrello dell'header
  var $badge = $('#badge-carrello');
  var count = parseInt($badge.text(), 10) || 0;
  $badge.text(count + 1);

  // NOTA ARCHITETTURALE WSDA (Sezione 3.8):
  // In una futura versione dell'applicazione con backend reale,
  // l'istruzione alert() sottostante potrà essere sostituita da una richiesta AJAX:
  /*
  $.ajax({
    type: "POST",
    url: "/api/carrello",
    contentType: "application/json",
    data: JSON.stringify({ idProdotto: id, quantita: 1 }),
    success: function(response) { ... },
    error: function(err) { ... }
  });
  */

  alert('Prodotto aggiunto al carrello!\n\nID: ' + id + '\nNome: ' + nome);
}

/**
 * Inizializza il contatore degli articoli presenti nel carrello nell'header (Sezione 3.1)
 * leggendo asincronamente il contenuto iniziale da carrello.xml.
 */
function inizializzaContatoreCarrello() {
  $.ajax({
    type: 'GET',
    url: 'xml/carrello.xml',
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      var totale = 0;
      $(xmlDoc).find('elemento').each(function () {
        var q = parseInt($(this).find('quantita').text(), 10) || 0;
        totale += q;
      });
      $('#badge-carrello').text(totale);
    },
    error: function () {
      // In caso di errore mantiene il valore di fallback predefinito
    }
  });
}

/**
 * Utility per prevenire iniezioni e problemi di rendering con caratteri speciali in stringhe HTML
 */
function escapeHtml(text) {
  if (!text) return '';
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}

/**
 * Utility per eseguire l'escape degli apici nei gestori di evento inline
 */
function escapeQuotes(text) {
  if (!text) return '';
  return text.replace(/'/g, "\\'").replace(/"/g, '&quot;');
}
