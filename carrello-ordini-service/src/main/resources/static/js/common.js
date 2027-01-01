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
var AUTH_API_BASE = '/api/auth';
var PROFILO_API_URL = '/api/profilo';
var ADMIN_UTENTI_API_URL = '/api/admin/utenti';
var utenteAutenticatoCorrente = null;
var redirectAuthInCorso = false;

/**
 * Protezione CSRF: legge il token dal cookie XSRF-TOKEN impostato da Spring Security.
 */
function leggiTokenCsrf() {
  var match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
  return match ? decodeURIComponent(match[1]) : null;
}

/**
 * Allega il token a ogni richiesta che modifica dati verso le API di questo servizio.
 * Le chiamate al catalogo (altro servizio, sola lettura) non lo ricevono.
 */
$(document).ajaxSend(function (_event, xhr, settings) {
  var metodo = String(settings.type || 'GET').toUpperCase();
  if (metodo === 'GET' || String(settings.url).indexOf('/api/') !== 0) return;
  var token = leggiTokenCsrf();
  if (token) xhr.setRequestHeader('X-XSRF-TOKEN', token);
});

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
  if (xhr && xhr.responseJSON && xhr.responseJSON.messaggio) {
    return xhr.responseJSON.messaggio;
  }
  if (xhr && xhr.responseXML) {
    var msgXml = $(xhr.responseXML).find('messaggio').text().trim();
    if (msgXml) return msgXml;
  }
  if (xhr && xhr.responseText) {
    try {
      var jsonParsed = JSON.parse(xhr.responseText);
      if (jsonParsed && jsonParsed.messaggio) return jsonParsed.messaggio;
    } catch (eJson) {
      // Non JSON: prova XML
    }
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
      if (xhr && xhr.status === 401) {
        mostraToast('Effettua il login per aggiungere prodotti al carrello.', 'error');
        setTimeout(function () {
          window.location.href = 'login.html';
        }, 900);
        if (typeof onComplete === 'function') onComplete(false);
        return;
      }
      var msg = estraiMessaggioErroreXml(xhr, 'Impossibile aggiungere il prodotto al carrello.');
      mostraToast(msg, 'error');
      if (typeof onComplete === 'function') onComplete(false);
    }
  });
}

/**
 * Sincronizza il contatore articoli del carrello nell'header leggendo XML da /api/carrello?sync=false
 * solo se l'utente è autenticato.
 */
function aggiornaBadgeCarrelloDaServer() {
  if ($('#badge-carrello').length === 0) return;
  if (!utenteAutenticatoCorrente) {
    $('#badge-carrello').text('0');
    return;
  }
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

function aggiornaHeaderAuth(utente) {
  var $nav = $('.header-nav');
  if ($nav.length === 0) return;

  $nav.find('.js-auth-nav-item').remove();
  var $reservedStatic = $nav.find('.orders-link-btn:not(.js-auth-nav-item), .cart-link-btn:not(.js-auth-nav-item)');

  if (utente && utente.authenticated) {
    $reservedStatic.show();
    if (utente.ruolo === 'ADMIN') {
      $nav.append(
        '<a href="admin.html" class="orders-link-btn js-auth-nav-item" title="Area Amministrazione Utenti">' +
        '<span>Area Admin</span></a>'
      );
    }
    $nav.append(
      '<a href="profilo.html" class="nav-user-pill js-auth-nav-item" title="Gestisci il tuo profilo">' +
      '<span>' + escapeHtml(utente.username) + '</span></a>'
    );
    $nav.append(
      '<button type="button" class="nav-logout-btn js-auth-nav-item" id="btn-logout-header">Esci</button>'
    );
  } else {
    $reservedStatic.hide();
    $nav.append(
      '<a href="login.html" class="orders-link-btn js-auth-nav-item">Accedi</a>'
    );
    $nav.append(
      '<a href="register.html" class="cart-link-btn js-auth-nav-item">Registrati</a>'
    );
  }
}

function eseguiLogout() {
  $.ajax({
    type: 'POST',
    url: AUTH_API_BASE + '/logout',
    success: function () {
      window.location.href = 'index.html';
    },
    error: function () {
      window.location.href = 'index.html';
    }
  });
}

$(document).ready(function () {
  $(document).on('click', '#btn-logout-header', function () {
    eseguiLogout();
  });

  $(document).ajaxError(function (_event, xhr, settings) {
    if (!xhr || xhr.status !== 401 || redirectAuthInCorso) return;
    var url = settings && settings.url ? String(settings.url) : '';
    var method = settings && settings.type ? String(settings.type).toUpperCase() : 'GET';
    if (url.indexOf('/api/') !== 0) return;
    if (url.indexOf('/api/auth/login') === 0 || url.indexOf('/api/auth/me') === 0) return;
    if (url.indexOf('/api/carrello') === 0 && method === 'POST') return;

    redirectAuthInCorso = true;
    mostraToast(estraiMessaggioErroreXml(xhr, 'Sessione scaduta o account non attivo.'), 'error');
    setTimeout(function () {
      window.location.href = 'login.html';
    }, 900);
  });

  $.ajax({
    type: 'GET',
    url: AUTH_API_BASE + '/me',
    dataType: 'json',
    cache: false,
    success: function (data) {
      utenteAutenticatoCorrente = (data && data.authenticated) ? data : null;
      aggiornaHeaderAuth(utenteAutenticatoCorrente);
      aggiornaBadgeCarrelloDaServer();
      $(document).trigger('auth:loaded', [utenteAutenticatoCorrente]);
    },
    error: function () {
      utenteAutenticatoCorrente = null;
      aggiornaHeaderAuth(null);
      $(document).trigger('auth:loaded', [null]);
    }
  });
});
