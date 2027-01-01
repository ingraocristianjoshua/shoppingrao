/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Terzo Rilascio
 * File: js/prodotti.js
 * Descrizione: Logica della pagina principale del catalogo prodotti.
 *              - Caricamento XML dinamico dal Servizio 2 (Jakarta EE Archivio Prodotti)
 *              - Filtraggio live multi-campo e ordinamento lato client
 *              - Finestra modale dettagli prodotto
 *              - Aggiunta reale al carrello su DB tramite API REST del Servizio 1
 * ==============================================================================
 */

var prodottiCorrenti = [];
var erroreCaricamentoCatalogo = false;

$(document).ready(function () {
  inizializzaEventi();
  aggiornaBadgeCarrelloDaServer();
});

function inizializzaEventi() {
  // Selezione categoria -> chiamata AJAX XML verso il Servizio 2 (archivio prodotti)
  $('#categoria-select').on('change', function () {
    var valoreSelezionato = $(this).val();
    if (!valoreSelezionato) return;

    var limit = leggiLimiteProdotti();
    if (limit === false) {
      // Limite non valido: si svuota il campo e si carica comunque la categoria scelta
      $('#limite-prodotti-input').val('');
      limit = null;
    }

    $('#categoria-select').addClass('is-selected');

    var urlXml = determinaFileXml(valoreSelezionato, limit);
    caricaProdottiCategoria(urlXml);
  });

  // Limite libero numero massimo di prodotti casuali (1..50, vuoto = default server)
  $('#limite-prodotti-input').on('keydown', function (e) {
    if (e.key === 'Enter' || e.keyCode === 13) {
      e.preventDefault();
      var raw = String($(this).val() || '').trim();
      $(this).data('lastCommitted', raw);
      applicaLimiteDaInput(true);
    }
  });

  $('#limite-prodotti-input').on('change', function () {
    var raw = String($(this).val() || '').trim();
    var lastCommitted = $(this).data('lastCommitted');
    if (lastCommitted !== undefined && raw === lastCommitted) {
      $(this).removeData('lastCommitted');
      return;
    }
    $(this).removeData('lastCommitted');
    applicaLimiteDaInput(false);
  });

  // Ricerca in tempo reale e pulsante svuotamento rapido
  $('#campo-ricerca').on('input', function () {
    $('#btn-svuota-ricerca').toggle($(this).val().length > 0);
    applicaFiltriEOrdinamento();
  });

  $('#btn-svuota-ricerca').on('click', function () {
    $('#campo-ricerca').val('').focus();
    $(this).hide();
    applicaFiltriEOrdinamento();
  });

  // Ordinamento client-side
  $('#ordinamento-select').on('change', function () {
    $(this).toggleClass('is-selected', $(this).val() !== 'casuale');
    applicaFiltriEOrdinamento();
  });

  // Delegazione click sulle card per aprire la modale dettagli
  $(document).on('click', '.js-apri-dettagli', function () {
    var id = $(this).closest('.product-card').data('id');
    apriModaleDettagli(id);
  });

  // Delegazione click sulle card per aggiunta reale al carrello
  $(document).on('click', '.js-aggiungi-carrello', function () {
    var $card = $(this).closest('.product-card');
    var id = $card.data('id');
    var prod = prodottiCorrenti.find(function (p) {
      return String(p.id) === String(id);
    });
    if (prod) {
      aggiungiAlCarrello(prod.id, prod.nome);
    }
  });

  // Chiusura modale
  $(document).on('click', '#btn-chiudi-modale, #modal-btn-close-footer', function (e) {
    e.preventDefault();
    chiudiModaleDettagli();
  });

  $('#modale-dettagli').on('click', function (e) {
    if (e.target === this) {
      chiudiModaleDettagli();
    }
  });

  $(document).on('keydown', function (e) {
    if (e.key === 'Escape' || e.keyCode === 27) {
      chiudiModaleDettagli();
    }
  });
}

/**
 * Legge e valida il limite massimo libero (1..50) inserito dall'utente.
 * Ritorna: null se vuoto (usa default server), intero 1..50 se valido, false se non valido.
 */
function leggiLimiteProdotti() {
  var raw = String($('#limite-prodotti-input').val() || '').trim();
  if (raw === '') {
    return null;
  }
  if (!/^\d+$/.test(raw)) {
    mostraToast('Inserisci un numero intero compreso tra 1 e 50.', 'error');
    return false;
  }
  var parsed = parseInt(raw, 10);
  if (parsed < 1 || parsed > 50) {
    mostraToast('Inserisci un numero intero compreso tra 1 e 50.', 'error');
    return false;
  }
  return parsed;
}

function applicaLimiteDaInput(_forceReload) {
  var limit = leggiLimiteProdotti();
  $('#limite-prodotti-input').toggleClass('is-selected', limit !== null && limit !== false);
  if (limit === false) {
    return;
  }
  var categoria = $('#categoria-select').val();
  if (categoria) {
    caricaProdottiCategoria(determinaFileXml(categoria, limit));
  }
}

/**
 * Determina l'URL dell'endpoint XML del Servizio 2 (Archivio Prodotti Jakarta EE)
 */
function determinaFileXml(categoriaVal, limit) {
  var val = String(categoriaVal || '').toLowerCase().trim();
  var hasLimit = limit !== null && limit !== undefined;
  if (val === 'tutte') {
    return hasLimit ? ARCHIVIO_API_BASE + '?limit=' + encodeURIComponent(limit) : ARCHIVIO_API_BASE;
  }
  return ARCHIVIO_API_BASE + '?categoria=' + encodeURIComponent(val)
    + (hasLimit ? '&limit=' + encodeURIComponent(limit) : '');
}

/**
 * Richiesta AJAX jQuery verso il Servizio 2 (Archivio Prodotti)
 */
function caricaProdottiCategoria(urlApiXml) {
  $('#campo-ricerca').val('');
  $('#btn-svuota-ricerca').hide();
  $('#ordinamento-select').val('casuale').removeClass('is-selected');
  erroreCaricamentoCatalogo = false;

  $('#griglia-prodotti').html(
    '<div class="message-box" style="grid-column: 1 / -1;">' +
    '  <div class="loading-spinner" aria-hidden="true"></div>' +
    '  <p>Caricamento prodotti casuali dal servizio Archivio Prodotti in corso...</p>' +
    '</div>'
  );
  $('#nessun-risultato').hide();

  $.ajax({
    type: 'GET',
    url: urlApiXml,
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      prodottiCorrenti = estraiDatiDaXml(xmlDoc);

      var nomeCategoria = $('#categoria-select option:selected').text();
      $('#categoria-attiva-badge').text(nomeCategoria);

      applicaFiltriEOrdinamento();
    },
    error: function (xhr) {
      prodottiCorrenti = [];
      erroreCaricamentoCatalogo = true;
      $('#contatore-prodotti').text('Errore caricamento categoria');
      var msgErrore = estraiMessaggioErroreXml(
        xhr,
        'Impossibile contattare il servizio Archivio Prodotti (porta 8081).'
      );

      $('#griglia-prodotti').html(
        '<div class="message-box" style="grid-column: 1 / -1;">' +
        '  <svg class="msg-icon-svg" viewBox="0 0 24 24" aria-hidden="true">' +
        '    <circle cx="12" cy="12" r="10"></circle>' +
        '    <line x1="12" y1="8" x2="12" y2="12"></line>' +
        '    <line x1="12" y1="16" x2="12.01" y2="16"></line>' +
        '  </svg>' +
        '  <h3>Errore nel caricamento del catalogo</h3>' +
        '  <p>' + escapeHtml(msgErrore) + '</p>' +
        '</div>'
      );
      mostraToast(msgErrore, 'error');
    }
  });
}

function estraiDatiDaXml(xmlDoc) {
  var listaProdotti = [];
  $(xmlDoc).find('prodotto').each(function () {
    var $p = $(this);
    listaProdotti.push({
      id: $p.find('id').text().trim(),
      nome: $p.find('nome').text().trim(),
      descrizione: $p.find('descrizione').text().trim(),
      prezzo: parseFloat($p.find('prezzo').text().trim()),
      marca: $p.find('marca').text().trim(),
      immagine: $p.find('immagine').text().trim(),
      disponibilita: $p.find('disponibilita').text().trim()
    });
  });
  return listaProdotti;
}

function applicaFiltriEOrdinamento() {
  if (erroreCaricamentoCatalogo) {
    return;
  }
  if (!prodottiCorrenti || prodottiCorrenti.length === 0) {
    if ($('#categoria-select').val()) {
      visualizzaProdotti([]);
    }
    return;
  }

  var query = $('#campo-ricerca').val().toLowerCase().trim();
  var criterio = $('#ordinamento-select').val();

  var filtrati = prodottiCorrenti.filter(function (p) {
    if (!query) return true;
    var testoCompleto = (p.nome + ' ' + p.descrizione + ' ' + p.marca).toLowerCase();
    var paroleChiave = query.split(/\s+/).filter(Boolean);
    return paroleChiave.every(function (parola) {
      return testoCompleto.indexOf(parola) !== -1;
    });
  });

  if (criterio && criterio !== 'casuale') {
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
  }

  visualizzaProdotti(filtrati);
}

function visualizzaProdotti(prodotti) {
  var $griglia = $('#griglia-prodotti');
  $griglia.empty();

  $('#contatore-prodotti').text(prodotti.length + ' prodotti visualizzati');

  if (prodotti.length === 0) {
    $('#nessun-risultato').show();
    return;
  }

  $('#nessun-risultato').hide();

  $.each(prodotti, function (index, prodotto) {
    $griglia.append(creaCardProdotto(prodotto));
  });
}

function creaCardProdotto(p) {
  var badgeClass = getClasseBadgeDisponibilita(p.disponibilita);
  var prezzoFormattato = p.prezzo.toFixed(2) + ' €';

  return (
    '<article class="product-card" data-id="' + escapeHtml(p.id) + '">' +
    '  <div class="card-image-box js-apri-dettagli" title="Clicca per visualizzare i dettagli">' +
    '    <img src="' + escapeHtml(p.immagine) + '" alt="' + escapeHtml(p.nome) + '" class="card-image" loading="lazy">' +
    '    <span class="badge-availability ' + badgeClass + '">' + escapeHtml(p.disponibilita) + '</span>' +
    '  </div>' +
    '  <div class="card-body">' +
    '    <span class="card-brand">' + escapeHtml(p.marca) + '</span>' +
    '    <h3 class="card-title js-apri-dettagli" title="Clicca per visualizzare i dettagli">' + escapeHtml(p.nome) + '</h3>' +
    '    <p class="card-desc">' + escapeHtml(p.descrizione) + '</p>' +
    '    <div class="card-price-row">' +
    '      <span class="card-price-label">Prezzo</span>' +
    '      <span class="card-price-value">' + prezzoFormattato + '</span>' +
    '    </div>' +
    '    <div class="card-actions">' +
    '      <button type="button" class="btn btn-secondary js-apri-dettagli">Visualizza dettagli</button>' +
    '      <button type="button" class="btn btn-primary js-aggiungi-carrello">Aggiungi al carrello</button>' +
    '    </div>' +
    '  </div>' +
    '</article>'
  );
}

function apriModaleDettagli(idProdotto) {
  var prodotto = prodottiCorrenti.find(function (p) {
    return String(p.id) === String(idProdotto);
  });

  if (!prodotto) {
    mostraToast('Dettagli prodotto non disponibili.', 'error');
    return;
  }

  $('#modal-img').attr('src', prodotto.immagine).attr('alt', prodotto.nome);
  $('#modal-nome').text(prodotto.nome);
  $('#modal-id').text('ID Prodotto: #' + prodotto.id);
  $('#modal-marca').text(prodotto.marca);
  $('#modal-desc').text(prodotto.descrizione);
  $('#modal-prezzo').text(prodotto.prezzo.toFixed(2) + ' €');

  var $badge = $('#modal-disponibilita');
  $badge.text(prodotto.disponibilita);
  $badge.removeClass('badge-disponibile badge-esaurimento badge-nondisponibile');
  $badge.addClass(getClasseBadgeDisponibilita(prodotto.disponibilita));

  $('#modal-btn-add')
    .off('click')
    .on('click', function () {
      aggiungiAlCarrello(prodotto.id, prodotto.nome);
    });

  var $modal = $('#modale-dettagli');
  $('body').addClass('modal-open');
  $modal.css('display', 'flex');
  setTimeout(function () {
    $modal.addClass('active');
  }, 10);
}

function chiudiModaleDettagli() {
  var $modal = $('#modale-dettagli');
  $modal.removeClass('active');
  $('body').removeClass('modal-open');
  setTimeout(function () {
    if (!$modal.hasClass('active')) {
      $modal.css('display', 'none');
    }
  }, 260);
}

/**
 * Aggiunge realmente il prodotto al carrello sul database tramite API del Servizio 1.
 */
function aggiungiAlCarrello(id, nome) {
  aggiungiArticoloAlCarrello(id, nome);
}
