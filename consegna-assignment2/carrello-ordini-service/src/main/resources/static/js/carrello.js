/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio (Back-end e Persistenza)
 * File: js/carrello.js
 * Descrizione: Gestione persistente del carrello tramite API XML di Spring Boot
 *              (/api/carrello e /api/ordini/checkout) su database MySQL.
 * ==============================================================================
 */

var elementiCarrello = [];
var prodottiNonDisponibili = {};
var azioneModaleInAttesa = null;
var richiesteInCorso = {};

$(document).ready(function () {
  inizializzaModaleConferma();
  $(document).on('keydown', '.qty-input', function (e) {
    if (e.key === 'Enter' || e.keyCode === 13) {
      e.preventDefault();
      var idProdotto = $(this).data('id-prodotto');
      confermaModificaQuantitaInput(idProdotto);
    }
  });
  caricaCarrelloDalServer();
});

function inizializzaModaleConferma() {
  $('#btn-chiudi-modale-rimozione, #btn-annulla-rimozione').on('click', chiudiModaleConferma);
  $('#btn-conferma-rimozione').on('click', function () {
    var azione = azioneModaleInAttesa;
    chiudiModaleConferma();
    if (typeof azione === 'function') {
      azione();
    }
  });
  $('#modale-conferma-rimozione').on('click', function (e) {
    if (e.target === this) {
      chiudiModaleConferma();
    }
  });
  $(document).on('keydown', function (e) {
    if ((e.key === 'Escape' || e.keyCode === 27) && $('#modale-conferma-rimozione').hasClass('active')) {
      chiudiModaleConferma();
    }
  });
}

function apriModaleConferma(titolo, testo, testoBottone, onConferma) {
  azioneModaleInAttesa = onConferma;
  $('#modal-rimozione-titolo').text(titolo);
  $('#modal-rimozione-testo').text(testo);
  $('#btn-conferma-rimozione').text(testoBottone);
  var $modal = $('#modale-conferma-rimozione');
  $('body').addClass('modal-open');
  $modal.css('display', 'flex');
  setTimeout(function () {
    $modal.addClass('active');
  }, 10);
}

function apriModaleRimozione(item) {
  apriModaleConferma(
    'Rimuovi dal carrello',
    'Vuoi rimuovere "' + item.nome + '" dal carrello?',
    'Rimuovi',
    function () {
      rimuoviProdotto(item.idProdotto);
    }
  );
}

function chiediSvuotaCarrello() {
  if (elementiCarrello.length === 0) return;
  apriModaleConferma(
    'Svuota carrello',
    'Vuoi rimuovere tutti i prodotti attualmente presenti nel carrello?',
    'Svuota tutto',
    svuotaCarrello
  );
}

function chiudiModaleConferma() {
  azioneModaleInAttesa = null;
  var $modal = $('#modale-conferma-rimozione');
  $modal.removeClass('active');
  $('body').removeClass('modal-open');
  setTimeout(function () {
    if (!$modal.hasClass('active')) {
      $modal.css('display', 'none');
    }
  }, 220);
}

function caricaCarrelloDalServer() {
  $('#corpo-tabella-carrello').html(
    '<tr><td colspan="5" class="message-box"><div class="loading-spinner" aria-hidden="true"></div><p>Caricamento del carrello dal server...</p></td></tr>'
  );

  $.ajax({
    type: 'GET',
    url: CARRELLO_API_URL,
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc, _textStatus, xhr) {
      elementiCarrello = estraiElementiCarrello(xmlDoc);
      prodottiNonDisponibili = estraiIdsNonDisponibili(xhr);
      mostraBannerAvvisi(estraiAvvisiSync(xhr));
      renderizzaCarrello();
      aggiornaTotali();
    },
    error: function (xhr) {
      var msg = estraiMessaggioErroreXml(xhr, 'Impossibile caricare il carrello dal server.');
      $('#contenitore-carrello').html(
        '<div class="message-box">' +
        '  <h3>Errore nel caricamento del carrello</h3>' +
        '  <p>' + escapeHtml(msg) + '</p>' +
        '</div>'
      );
      mostraToast(msg, 'error');
    }
  });
}

function estraiElementiCarrello(xmlDoc) {
  var items = [];
  $(xmlDoc).find('elemento').each(function () {
    var $el = $(this);
    items.push({
      idProdotto: $el.find('idProdotto').text().trim(),
      nome: $el.find('nome').text().trim(),
      prezzoUnitario: parseFloat($el.find('prezzoUnitario').text().trim()),
      quantita: parseInt($el.find('quantita').text().trim(), 10),
      immagine: $el.find('immagine').text().trim()
    });
  });
  return items;
}

// Legge gli avvisi operativi dagli header HTTP per mantenere il body XML conforme a carrello.xsd
function estraiAvvisiSync(xhr) {
  if (!xhr || typeof xhr.getResponseHeader !== 'function') return [];
  var raw = xhr.getResponseHeader('X-Carrello-Avvisi');
  if (!raw) return [];
  var decoded = raw;
  try {
    decoded = decodeURIComponent(raw);
  } catch (e) {
    // Fallback al testo originale se non URL-encoded
  }
  return decoded.split(' | ').map(function (s) { return s.trim(); }).filter(Boolean);
}

function estraiIdsNonDisponibili(xhr) {
  var map = {};
  if (!xhr || typeof xhr.getResponseHeader !== 'function') return map;
  var raw = xhr.getResponseHeader('X-Carrello-Non-Disponibili');
  if (!raw) return map;
  raw.split(',').forEach(function (id) {
    var trimmed = id.trim();
    if (trimmed) map[trimmed] = true;
  });
  return map;
}

function mostraBannerAvvisi(avvisi) {
  var $banner = $('#banner-avvisi-carrello');
  if (!avvisi || avvisi.length === 0) {
    $banner.hide().empty();
    return;
  }
  var html = '<strong>Aggiornamenti dal catalogo:</strong><ul>';
  avvisi.forEach(function (msg) {
    html += '<li>' + escapeHtml(msg) + '</li>';
  });
  html += '</ul>';
  $banner.html(html).show();
}

function renderizzaCarrello() {
  var $tbody = $('#corpo-tabella-carrello');
  $tbody.empty();

  if (elementiCarrello.length === 0) {
    mostraCarrelloVuoto();
    return;
  }

  $('#sezione-carrello-vuoto').hide();
  $('#sezione-carrello-pieno').show();
  $('#btn-svuota-carrello').show();

  $.each(elementiCarrello, function (index, item) {
    var totaleParziale = item.prezzoUnitario * item.quantita;
    var isNonDisponibile = !!prodottiNonDisponibili[String(item.idProdotto)];
    var rowClass = isNonDisponibile ? ' class="cart-row-unavailable"' : '';
    var minusDisabled = isNonDisponibile ? ' disabled' : '';
    var inputDisabled = isNonDisponibile ? ' disabled' : '';
    var plusDisabled = (isNonDisponibile || item.quantita >= 99) ? ' disabled' : '';
    var applyDisabled = isNonDisponibile ? ' disabled' : '';
    var badgeHtml = isNonDisponibile
      ? '<div class="cart-item-status"><span class="badge-availability badge-nondisponibile">Non disponibile</span></div>'
      : '';

    var rigaHtml =
      '<tr id="riga-carrello-' + escapeHtml(item.idProdotto) + '"' + rowClass + '>' +
      '  <td data-label="Prodotto">' +
      '    <div class="cart-product-cell">' +
      '      <img src="' + escapeHtml(item.immagine) + '" alt="' + escapeHtml(item.nome) + '" class="cart-item-img">' +
      '      <div>' +
      '        <div class="cart-item-title">' + escapeHtml(item.nome) + '</div>' +
      '        <div class="cart-item-id">ID: #' + escapeHtml(item.idProdotto) + '</div>' +
      badgeHtml +
      '      </div>' +
      '    </div>' +
      '  </td>' +
      '  <td data-label="Prezzo Unitario">' +
      '    <span class="cart-unit-price">' + item.prezzoUnitario.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td data-label="Quantità">' +
      '    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; justify-content: flex-end;">' +
      '      <div class="qty-controller">' +
      '        <button type="button" class="qty-btn js-qty-minus" onclick="cambiaQuantitaDelta(\'' + escapeHtml(item.idProdotto) + '\', -1)" title="Diminuisci quantità"' + minusDisabled + '>&minus;</button>' +
      '        <input type="number" id="input-qty-' + escapeHtml(item.idProdotto) + '" data-id-prodotto="' + escapeHtml(item.idProdotto) + '" class="qty-input" value="' + item.quantita + '" min="1" max="99"' + inputDisabled + '>' +
      '        <button type="button" class="qty-btn js-qty-plus" onclick="cambiaQuantitaDelta(\'' + escapeHtml(item.idProdotto) + '\', 1)" title="Aumenta quantità"' + plusDisabled + '>&plus;</button>' +
      '      </div>' +
      '      <button type="button" class="btn-update-qty js-qty-apply" onclick="confermaModificaQuantitaInput(\'' + escapeHtml(item.idProdotto) + '\')" title="Applica nuova quantità"' + applyDisabled + '>' +
      '        Aggiorna quantità' +
      '      </button>' +
      '    </div>' +
      '  </td>' +
      '  <td data-label="Totale Parziale">' +
      '    <span class="cart-subtotal" id="subtotale-' + escapeHtml(item.idProdotto) + '">' + totaleParziale.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td data-label="Azione">' +
      '    <button type="button" class="btn btn-danger" onclick="chiediRimozioneProdotto(\'' + escapeHtml(item.idProdotto) + '\')" title="Rimuovi prodotto dal carrello">' +
      '      Rimuovi' +
      '    </button>' +
      '  </td>' +
      '</tr>';

    $tbody.append(rigaHtml);
  });
}

function chiediRimozioneProdotto(idProdotto) {
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });
  if (!item) return;
  apriModaleRimozione(item);
}

function setRigaLoading(idProdotto, isLoading) {
  var $riga = $('#riga-carrello-' + idProdotto);
  $riga.find('.js-qty-minus, .js-qty-apply, .qty-input').prop('disabled', isLoading);
  if (isLoading) {
    $riga.find('.js-qty-plus').prop('disabled', true);
  }
}

function cambiaQuantitaDelta(idProdotto, delta) {
  if (richiesteInCorso[idProdotto]) return;
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });
  if (!item) return;

  var nuovaQuantita = item.quantita + delta;
  if (nuovaQuantita < 1) {
    apriModaleRimozione(item);
    return;
  }
  if (nuovaQuantita > 99) {
    mostraToast('Quantità massima consentita: 99.', 'error');
    return;
  }

  inviaAggiornamentoQuantita(item, nuovaQuantita);
}

function confermaModificaQuantitaInput(idProdotto) {
  if (richiesteInCorso[idProdotto]) return;
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });
  if (!item) return;

  var inputVal = parseInt($('#input-qty-' + idProdotto).val(), 10);
  if (isNaN(inputVal) || inputVal < 1 || inputVal > 99) {
    mostraToast('Inserisci una quantità valida tra 1 e 99.', 'error');
    $('#input-qty-' + idProdotto).val(item.quantita);
    return;
  }

  inviaAggiornamentoQuantita(item, inputVal);
}

function inviaAggiornamentoQuantita(item, nuovaQuantita) {
  richiesteInCorso[item.idProdotto] = true;
  setRigaLoading(item.idProdotto, true);

  $.ajax({
    type: 'PUT',
    url: CARRELLO_API_URL + '/' + encodeURIComponent(item.idProdotto) + '?quantita=' + encodeURIComponent(nuovaQuantita),
    dataType: 'xml',
    success: function (xmlDoc) {
      delete richiesteInCorso[item.idProdotto];
      elementiCarrello = estraiElementiCarrello(xmlDoc);
      // Ri-renderizza l'intero carrello per riflettere eventuali prezzi/nomi riallineati dal Servizio 2
      renderizzaCarrello();
      aggiornaTotali();
      mostraToast('Quantità aggiornata per "' + item.nome + '".', 'success');
    },
    error: function (xhr) {
      delete richiesteInCorso[item.idProdotto];
      renderizzaCarrello();
      mostraToast(estraiMessaggioErroreXml(xhr, 'Errore nell\'aggiornamento della quantità.'), 'error');
    }
  });
}

function rimuoviProdotto(idProdotto) {
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });
  if (!item) return;

  $.ajax({
    type: 'DELETE',
    url: CARRELLO_API_URL + '/' + encodeURIComponent(idProdotto),
    dataType: 'xml',
    success: function (xmlDoc) {
      delete prodottiNonDisponibili[String(idProdotto)];
      elementiCarrello = estraiElementiCarrello(xmlDoc);
      aggiornaTotali();

      $('#riga-carrello-' + idProdotto).fadeOut(220, function () {
        $(this).remove();
        if (elementiCarrello.length === 0) {
          mostraBannerAvvisi([]);
          mostraCarrelloVuoto();
        }
      });
      mostraToast('"' + item.nome + '" rimosso dal carrello.', 'success');
    },
    error: function (xhr) {
      mostraToast(estraiMessaggioErroreXml(xhr, 'Errore nella rimozione del prodotto.'), 'error');
    }
  });
}

function svuotaCarrello() {
  $.ajax({
    type: 'DELETE',
    url: CARRELLO_API_URL,
    dataType: 'xml',
    success: function () {
      elementiCarrello = [];
      prodottiNonDisponibili = {};
      mostraBannerAvvisi([]);
      aggiornaTotali();
      mostraCarrelloVuoto();
      mostraToast('Carrello svuotato.', 'success');
    },
    error: function (xhr) {
      mostraToast(estraiMessaggioErroreXml(xhr, 'Impossibile svuotare il carrello.'), 'error');
    }
  });
}

function aggiornaTotali() {
  var totaleComplessivo = 0;
  var totaleArticoli = 0;

  $.each(elementiCarrello, function (index, item) {
    totaleComplessivo += item.prezzoUnitario * item.quantita;
    totaleArticoli += item.quantita;
  });

  $('#subtotale-complessivo').text(totaleComplessivo.toFixed(2) + ' €');
  $('#totale-complessivo').text(totaleComplessivo.toFixed(2) + ' €');
  $('#contatore-elementi-carrello').text(totaleArticoli + ' articoli presenti nel carrello');
}

function mostraCarrelloVuoto() {
  $('#sezione-carrello-pieno').hide();
  $('#btn-svuota-carrello').hide();
  $('#sezione-carrello-vuoto').fadeIn(200);
  $('#contatore-elementi-carrello').text('0 articoli');
}

/**
 * Esegue il checkout reale sul backend (rivalida prezzi/disponibilità, salva ordine, svuota carrello).
 */
function eseguiCheckout() {
  if (elementiCarrello.length === 0) {
    mostraToast('Il carrello è vuoto!', 'error');
    return;
  }

  var $btn = $('#btn-checkout');
  $btn.prop('disabled', true).text('Verifica e invio ordine...');

  $.ajax({
    type: 'POST',
    url: ORDINI_API_URL + '/checkout',
    dataType: 'xml',
    success: function (xmlDoc) {
      var idOrdine = $(xmlDoc).find('idOrdine').text().trim();
      window.location.href = 'conferma.html?idOrdine=' + encodeURIComponent(idOrdine);
    },
    error: function (xhr) {
      $btn.prop('disabled', false).text('Procedi al Checkout');
      mostraToast(estraiMessaggioErroreXml(xhr, 'Impossibile completare il checkout.'), 'error');
      // Ricarica il carrello così eventuali prezzi aggiornati dal server compaiono subito
      caricaCarrelloDalServer();
    }
  });
}
