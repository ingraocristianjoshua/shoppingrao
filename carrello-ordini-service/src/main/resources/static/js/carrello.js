/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio (Back-end e Persistenza)
 * File: js/carrello.js
 * Descrizione: Gestione persistente del carrello tramite API XML di Spring Boot
 *              (/api/carrello e /api/ordini/checkout) su database MySQL.
 * ==============================================================================
 */

var elementiCarrello = [];
var idRimozioneInAttesa = null;

$(document).ready(function () {
  inizializzaModaleRimozione();
  caricaCarrelloDalServer();
});

function inizializzaModaleRimozione() {
  $('#btn-chiudi-modale-rimozione, #btn-annulla-rimozione').on('click', chiudiModaleRimozione);
  $('#btn-conferma-rimozione').on('click', function () {
    var id = idRimozioneInAttesa;
    chiudiModaleRimozione();
    if (id !== null) {
      rimuoviProdotto(id);
    }
  });
  $('#modale-conferma-rimozione').on('click', function (e) {
    if (e.target === this) {
      chiudiModaleRimozione();
    }
  });
  $(document).on('keydown', function (e) {
    if ((e.key === 'Escape' || e.keyCode === 27) && $('#modale-conferma-rimozione').hasClass('active')) {
      chiudiModaleRimozione();
    }
  });
}

function apriModaleRimozione(item) {
  idRimozioneInAttesa = item.idProdotto;
  $('#modal-rimozione-testo').text('Vuoi rimuovere "' + item.nome + '" dal carrello?');
  var $modal = $('#modale-conferma-rimozione');
  $('body').addClass('modal-open');
  $modal.css('display', 'flex');
  setTimeout(function () {
    $modal.addClass('active');
  }, 10);
}

function chiudiModaleRimozione() {
  idRimozioneInAttesa = null;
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
    success: function (xmlDoc) {
      elementiCarrello = estraiElementiCarrello(xmlDoc);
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

function renderizzaCarrello() {
  var $tbody = $('#corpo-tabella-carrello');
  $tbody.empty();

  if (elementiCarrello.length === 0) {
    mostraCarrelloVuoto();
    return;
  }

  $('#sezione-carrello-vuoto').hide();
  $('#sezione-carrello-pieno').show();

  $.each(elementiCarrello, function (index, item) {
    var totaleParziale = item.prezzoUnitario * item.quantita;

    var rigaHtml =
      '<tr id="riga-carrello-' + escapeHtml(item.idProdotto) + '">' +
      '  <td data-label="Prodotto">' +
      '    <div class="cart-product-cell">' +
      '      <img src="' + escapeHtml(item.immagine) + '" alt="' + escapeHtml(item.nome) + '" class="cart-item-img">' +
      '      <div>' +
      '        <div class="cart-item-title">' + escapeHtml(item.nome) + '</div>' +
      '        <div class="cart-item-id">ID: #' + escapeHtml(item.idProdotto) + '</div>' +
      '      </div>' +
      '    </div>' +
      '  </td>' +
      '  <td data-label="Prezzo Unitario">' +
      '    <span class="cart-unit-price">' + item.prezzoUnitario.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td data-label="Quantità">' +
      '    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap; justify-content: flex-end;">' +
      '      <div class="qty-controller">' +
      '        <button type="button" class="qty-btn" onclick="cambiaQuantitaDelta(\'' + escapeHtml(item.idProdotto) + '\', -1)" title="Diminuisci quantità">&minus;</button>' +
      '        <input type="number" id="input-qty-' + escapeHtml(item.idProdotto) + '" class="qty-input" value="' + item.quantita + '" min="1" max="99">' +
      '        <button type="button" class="qty-btn" onclick="cambiaQuantitaDelta(\'' + escapeHtml(item.idProdotto) + '\', 1)" title="Aumenta quantità">&plus;</button>' +
      '      </div>' +
      '      <button type="button" class="btn-update-qty" onclick="confermaModificaQuantitaInput(\'' + escapeHtml(item.idProdotto) + '\')" title="Applica nuova quantità">' +
      '        Aggiorna quantità' +
      '      </button>' +
      '    </div>' +
      '  </td>' +
      '  <td data-label="Totale Parziale">' +
      '    <span class="cart-subtotal" id="subtotale-' + escapeHtml(item.idProdotto) + '">' + totaleParziale.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td data-label="Azione">' +
      '    <button type="button" class="btn btn-danger" onclick="rimuoviProdotto(\'' + escapeHtml(item.idProdotto) + '\')" title="Rimuovi prodotto dal carrello">' +
      '      Rimuovi' +
      '    </button>' +
      '  </td>' +
      '</tr>';

    $tbody.append(rigaHtml);
  });
}

function cambiaQuantitaDelta(idProdotto, delta) {
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });
  if (!item) return;

  var nuovaQuantita = item.quantita + delta;
  if (nuovaQuantita < 1) {
    apriModaleRimozione(item);
    return;
  }

  inviaAggiornamentoQuantita(item, nuovaQuantita);
}

function confermaModificaQuantitaInput(idProdotto) {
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
  $.ajax({
    type: 'PUT',
    url: CARRELLO_API_URL + '/' + encodeURIComponent(item.idProdotto) + '?quantita=' + encodeURIComponent(nuovaQuantita),
    dataType: 'xml',
    success: function (xmlDoc) {
      elementiCarrello = estraiElementiCarrello(xmlDoc);
      var aggiornato = elementiCarrello.find(function (el) {
        return String(el.idProdotto) === String(item.idProdotto);
      });
      if (aggiornato) {
        $('#input-qty-' + item.idProdotto).val(aggiornato.quantita);
        var sub = aggiornato.prezzoUnitario * aggiornato.quantita;
        $('#subtotale-' + item.idProdotto).text(sub.toFixed(2) + ' €');
      }
      aggiornaTotali();
      mostraToast('Quantità aggiornata per "' + item.nome + '".', 'success');
    },
    error: function (xhr) {
      $('#input-qty-' + item.idProdotto).val(item.quantita);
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
      elementiCarrello = estraiElementiCarrello(xmlDoc);
      aggiornaTotali();

      $('#riga-carrello-' + idProdotto).fadeOut(220, function () {
        $(this).remove();
        if (elementiCarrello.length === 0) {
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
  $('#sezione-carrello-vuoto').fadeIn(200);
  $('#contatore-elementi-carrello').text('0 articoli');
}

/**
 * Esegue il checkout reale sul backend (salva ordine su DB, svuota carrello e porta alla conferma).
 */
function eseguiCheckout() {
  if (elementiCarrello.length === 0) {
    mostraToast('Il carrello è vuoto!', 'error');
    return;
  }

  var $btn = $('#btn-checkout');
  $btn.prop('disabled', true).text('Invio ordine in corso...');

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
    }
  });
}
