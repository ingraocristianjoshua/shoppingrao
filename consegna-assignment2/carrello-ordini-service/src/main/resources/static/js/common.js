/**
 * Utility condivise tra tutte le pagine di shoppingrao.it:
 * - Configurazione endpoint Servizio 2 (Archivio Prodotti) e Servizio 1 (Carrello/Ordini)
 * - Escaping HTML sicuro
 * - Parsing risposte XML di errore
 * - Notifiche toast non bloccanti
 */

var ARCHIVIO_API_BASE = 'http://localhost:8081/archivio-prodotti/api/prodotti';
var CARRELLO_API_URL = '/api/carrello';
var ORDINI_API_URL = '/api/ordini';

function escapeHtml(text) {
  if (text === null || text === undefined) return '';
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}

/**
 * Estrae il messaggio di errore da una risposta XML <errore><messaggio>...</messaggio></errore>
 */
function estraiMessaggioErroreXml(xhr, fallbackMsg) {
  if (xhr && xhr.responseXML) {
    var msgXml = $(xhr.responseXML).find('messaggio').text().trim();
    if (msgXml) return msgXml;
  }
  if (xhr && xhr.responseText) {
    try {
      var parsed = $.parseXML(xhr.responseText);
      var msg = $(parsed).find('messaggio').text().trim();
      if (msg) return msg;
    } catch (e) {
      // Non XML valido: prosegue con il fallback
    }
  }
  if (xhr && xhr.status === 0) {
    return 'Impossibile contattare il server. Verifica che entrambi i servizi siano avviati.';
  }
  return fallbackMsg || 'Si è verificato un errore imprevisto.';
}

/**
 * Mostra una notifica toast visiva (successo o errore)
 */
function mostraToast(messaggio, tipo) {
  var $container = $('#toast-container');
  if ($container.length === 0) {
    $container = $('<div id="toast-container" class="toast-container" aria-live="polite"></div>');
    $('body').append($container);
  }

  var classeTipo = tipo === 'error' ? 'toast-error' : (tipo === 'success' ? 'toast-success' : '');
  var $toast = $('<div class="toast-msg ' + classeTipo + '"></div>').text(messaggio);
  $container.append($toast);

  setTimeout(function () {
    $toast.fadeOut(250, function () {
      $(this).remove();
    });
  }, 3500);
}

/**
 * Calcola il numero totale di articoli da una risposta XML <carrello>.
 */
function calcolaTotaleArticoliXml(xmlDoc) {
  var totale = 0;
  $(xmlDoc).find('elemento').each(function () {
    totale += parseInt($(this).find('quantita').text(), 10) || 0;
  });
  return totale;
}

/**
 * Restituisce la classe CSS del badge di disponibilità prodotto.
 */
function getClasseBadgeDisponibilita(disponibilita) {
  var dispLower = String(disponibilita || '').toLowerCase();
  if (dispLower.indexOf('esaurimento') !== -1) {
    return 'badge-esaurimento';
  }
  if (dispLower.indexOf('non') !== -1) {
    return 'badge-nondisponibile';
  }
  return 'badge-disponibile';
}

/**
 * Aggiunge un articolo al carrello via API REST XML del Servizio 1,
 * aggiorna il badge nell'header e notifica l'esito tramite toast.
 */
function aggiungiArticoloAlCarrello(idProdotto, nome, onComplete) {
  $.ajax({
    type: 'POST',
    url: CARRELLO_API_URL,
    data: { idProdotto: idProdotto, quantita: 1 },
    dataType: 'xml',
    success: function (xmlDoc) {
      $('#badge-carrello').text(calcolaTotaleArticoliXml(xmlDoc));
      mostraToast('"' + nome + '" aggiunto al carrello!', 'success');
      if (typeof onComplete === 'function') onComplete(true);
    },
    error: function (xhr) {
      var msg = estraiMessaggioErroreXml(xhr, 'Impossibile aggiungere il prodotto al carrello.');
      mostraToast(msg, 'error');
      if (typeof onComplete === 'function') onComplete(false);
    }
  });
}

/**
 * Sincronizza il contatore articoli del carrello nell'header leggendo XML da /api/carrello?sync=false
 * (solo DB locale, senza chiamare il Servizio 2 per ogni caricamento di catalogo/ordini).
 */
function aggiornaBadgeCarrelloDaServer() {
  $.ajax({
    type: 'GET',
    url: CARRELLO_API_URL + '?sync=false',
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      $('#badge-carrello').text(calcolaTotaleArticoliXml(xmlDoc));
    },
    error: function () {
      $('#badge-carrello').text('0');
    }
  });
}
