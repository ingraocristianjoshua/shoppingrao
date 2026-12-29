/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio
 * File: js/ordini.js
 * Descrizione: Carica lo storico degli ordini precedenti in formato XML,
 *              visualizza i dettagli di ciascun ordine (caricati via XML dal backend)
 *              e consente di ri-aggiungere al carrello i prodotti acquistati in passato.
 * ==============================================================================
 */

$(document).ready(function () {
  aggiornaBadgeCarrelloDaServer();
  caricaStoricoOrdini();

  // Delegazione per aprire/chiudere i dettagli di un ordine caricandoli in XML dal backend
  $(document).on('click', '.js-toggle-dettagli-ordine', function () {
    var $card = $(this).closest('.order-card');
    var idOrdine = $card.data('id-ordine');
    var $body = $card.find('.order-details-body');
    var $btn = $(this);

    if ($body.is(':visible')) {
      $body.slideUp(180);
      $btn.text('Visualizza dettagli');
      return;
    }

    if ($body.data('loaded')) {
      $body.slideDown(180);
      $btn.text('Nascondi dettagli');
      return;
    }

    $btn.prop('disabled', true).text('Caricamento...');
    $.ajax({
      type: 'GET',
      url: ORDINI_API_URL + '/' + encodeURIComponent(idOrdine),
      dataType: 'xml',
      cache: false,
      success: function (xmlDoc) {
        renderizzaDettagliOrdine($body, xmlDoc);
        $body.data('loaded', true).slideDown(180);
        $btn.prop('disabled', false).text('Nascondi dettagli');
      },
      error: function (xhr) {
        $btn.prop('disabled', false).text('Visualizza dettagli');
        mostraToast(estraiMessaggioErroreXml(xhr, 'Errore nel caricamento dei dettagli dell\'ordine.'), 'error');
      }
    });
  });

  // Aggiunta al carrello di un prodotto da un ordine precedente
  $(document).on('click', '.js-riordina-prodotto', function () {
    var idProdotto = $(this).data('id-prodotto');
    var nome = $(this).data('nome');
    var $btn = $(this);

    $btn.prop('disabled', true);
    $.ajax({
      type: 'POST',
      url: CARRELLO_API_URL,
      data: { idProdotto: idProdotto, quantita: 1 },
      dataType: 'xml',
      success: function (xmlDoc) {
        var totale = 0;
        $(xmlDoc).find('elemento').each(function () {
          totale += parseInt($(this).find('quantita').text(), 10) || 0;
        });
        $('#badge-carrello').text(totale);
        $btn.prop('disabled', false);
        mostraToast('"' + nome + '" aggiunto al carrello!', 'success');
      },
      error: function (xhr) {
        $btn.prop('disabled', false);
        mostraToast(estraiMessaggioErroreXml(xhr, 'Impossibile aggiungere il prodotto al carrello.'), 'error');
      }
    });
  });
});

function caricaStoricoOrdini() {
  $.ajax({
    type: 'GET',
    url: ORDINI_API_URL,
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      var $ordini = $(xmlDoc).find('ordine');
      var $lista = $('#lista-ordini');
      $lista.empty();

      if ($ordini.length === 0) {
        $('#contatore-ordini').text('0 ordini trovati');
        $('#nessun-ordine').show();
        return;
      }

      $('#nessun-ordine').hide();
      $('#contatore-ordini').text($ordini.length + ' ordini effettuati in precedenza');

      $ordini.each(function () {
        var $ord = $(this);
        var idOrdine = $ord.children('idOrdine').text().trim();
        var dataIso = $ord.children('dataOrdine').text().trim();
        var stato = $ord.children('stato').text().trim();
        var totale = parseFloat($ord.children('totaleComplessivo').text().trim()) || 0;
        var numArticoli = $ord.children('elementi').children('elemento').length;

        var cardHtml =
          '<article class="order-card" data-id-ordine="' + escapeHtml(idOrdine) + '">' +
          '  <div class="order-card-header">' +
          '    <div class="order-meta">' +
          '      <span class="order-id-label">Ordine #' + escapeHtml(idOrdine) + '</span>' +
          '      <span class="order-date-label">' + escapeHtml(formattaData(dataIso)) + ' &middot; ' + numArticoli + ' articoli</span>' +
          '      <span class="order-status-pill">' + escapeHtml(stato) + '</span>' +
          '    </div>' +
          '    <div class="order-header-right">' +
          '      <span class="order-total-label">' + totale.toFixed(2) + ' €</span>' +
          '      <button type="button" class="btn btn-secondary js-toggle-dettagli-ordine">Visualizza dettagli</button>' +
          '    </div>' +
          '  </div>' +
          '  <div class="order-details-body" style="display: none;"></div>' +
          '</article>';

        $lista.append(cardHtml);
      });
    },
    error: function (xhr) {
      var msg = estraiMessaggioErroreXml(xhr, 'Impossibile recuperare lo storico ordini.');
      $('#lista-ordini').empty();
      $('#contatore-ordini').text('Errore caricamento');
      $('#errore-ordini').text(msg).show();
      mostraToast(msg, 'error');
    }
  });
}

function renderizzaDettagliOrdine($container, xmlDoc) {
  $container.empty();
  var $elementi = $(xmlDoc).find('elemento');

  if ($elementi.length === 0) {
    $container.html('<p style="color: var(--text-secondary);">Nessun prodotto associato a questo ordine.</p>');
    return;
  }

  $elementi.each(function () {
    var $el = $(this);
    var idProdotto = $el.find('idProdotto').text().trim();
    var nome = $el.find('nome').text().trim();
    var prezzo = parseFloat($el.find('prezzoUnitario').text().trim()) || 0;
    var quantita = parseInt($el.find('quantita').text().trim(), 10) || 1;
    var immagine = $el.find('immagine').text().trim();
    var subtotale = prezzo * quantita;

    var rowHtml =
      '<div class="order-item-row">' +
      '  <div class="order-item-info">' +
      '    <img src="' + escapeHtml(immagine) + '" alt="' + escapeHtml(nome) + '" class="cart-item-img">' +
      '    <div>' +
      '      <div class="cart-item-title">' + escapeHtml(nome) + '</div>' +
      '      <div class="cart-item-id">ID Prodotto: #' + escapeHtml(idProdotto) + ' &middot; Prezzo unitario: ' + prezzo.toFixed(2) + ' € &middot; Quantità: ' + quantita + '</div>' +
      '    </div>' +
      '  </div>' +
      '  <div class="order-item-actions">' +
      '    <span class="cart-subtotal">' + subtotale.toFixed(2) + ' €</span>' +
      '    <button type="button" class="btn btn-primary js-riordina-prodotto" data-id-prodotto="' + escapeHtml(idProdotto) + '" data-nome="' + escapeHtml(nome) + '">' +
      '      Aggiungi al carrello' +
      '    </button>' +
      '  </div>' +
      '</div>';

    $container.append(rowHtml);
  });
}

function formattaData(isoStr) {
  if (!isoStr) return '';
  var d = new Date(isoStr);
  if (isNaN(d.getTime())) return isoStr;
  return d.toLocaleString('it-IT', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  });
}
