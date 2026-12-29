/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio (Back-end e Persistenza)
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

    var urlXml = determinaFileXml(valoreSelezionato);
    caricaProdottiCategoria(urlXml);
  });

  // Ricerca in tempo reale
  $('#campo-ricerca').on('input', function () {
    applicaFiltriEOrdinamento();
  });

  // Ordinamento client-side
  $('#ordinamento-select').on('change', function () {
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
 * Determina l'URL dell'endpoint XML del Servizio 2 (Archivio Prodotti Jakarta EE)
 */
function determinaFileXml(categoriaVal) {
  var val = String(categoriaVal || '').toLowerCase().trim();
  return ARCHIVIO_API_BASE + '?categoria=' + encodeURIComponent(val);
}

/**
 * Richiesta AJAX jQuery verso il Servizio 2 (Archivio Prodotti)
 */
function caricaProdottiCategoria(urlApiXml) {
  $('#campo-ricerca').val('');
  erroreCaricamentoCatalogo = false;

  $('#griglia-prodotti').html(
    '<div class="message-box" style="grid-column: 1 / -1;">' +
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
  var badgeClass = 'badge-disponibile';
  var dispLower = p.disponibilita.toLowerCase();
  if (dispLower.indexOf('esaurimento') !== -1) {
    badgeClass = 'badge-esaurimento';
  } else if (dispLower.indexOf('non') !== -1) {
    badgeClass = 'badge-nondisponibile';
  }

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
  var dispLower = prodotto.disponibilita.toLowerCase();
  if (dispLower.indexOf('esaurimento') !== -1) {
    $badge.addClass('badge-esaurimento');
  } else if (dispLower.indexOf('non') !== -1) {
    $badge.addClass('badge-nondisponibile');
  } else {
    $badge.addClass('badge-disponibile');
  }

  $('#modal-btn-add')
    .off('click')
    .on('click', function () {
      aggiungiAlCarrello(prodotto.id, prodotto.nome);
    });

  var $modal = $('#modale-dettagli');
  $modal.css('display', 'flex');
  setTimeout(function () {
    $modal.addClass('active');
  }, 10);
}

function chiudiModaleDettagli() {
  var $modal = $('#modale-dettagli');
  $modal.removeClass('active');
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
  $.ajax({
    type: 'POST',
    url: CARRELLO_API_URL,
    data: { idProdotto: id, quantita: 1 },
    dataType: 'xml',
    success: function (xmlDoc) {
      var totale = 0;
      $(xmlDoc).find('elemento').each(function () {
        totale += parseInt($(this).find('quantita').text(), 10) || 0;
      });
      $('#badge-carrello').text(totale);
      mostraToast('"' + nome + '" aggiunto al carrello!', 'success');
    },
    error: function (xhr) {
      var msg = estraiMessaggioErroreXml(xhr, 'Impossibile aggiungere il prodotto al carrello.');
      mostraToast(msg, 'error');
    }
  });
}
