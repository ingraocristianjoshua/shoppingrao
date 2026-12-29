/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Realizzazione del front-end di una piattaforma di e-commerce
 * File: js/carrello.js
 * Descrizione: Logica della seconda pagina (gestione del carrello).
 *              Caricamento asincrono AJAX con jQuery da xml/carrello.xml,
 *              creazione dinamica righe, modifica quantità (alert + ricalcolo
 *              lato client) e rimozione prodotti (alert + cancellazione DOM).
 * ==============================================================================
 */

// Array in memoria con gli elementi caricati dal file XML del carrello
var elementiCarrello = [];

/**
 * Inizializzazione al caricamento completo del DOM
 * Requisito Sezione 4.2: richiesta AJAX verso il file XML del carrello
 */
$(document).ready(function () {
  caricaCarrelloXml('xml/carrello.xml');
});

/**
 * Effettua la richiesta AJAX tramite jQuery verso il file XML del carrello.
 * Requisito: Sezione 4.2
 * 1. leggere il file XML;
 * 2. individuare gli elementi del carrello;
 * 3. creare dinamicamente le righe o le schede del carrello;
 * 4. calcolare il totale di ciascun elemento;
 * 5. calcolare il totale complessivo.
 * 
 * @param {string} urlXml Percorso del file XML da caricare
 */
function caricaCarrelloXml(urlXml) {
  $('#corpo-tabella-carrello').html(
    '<tr><td colspan="5" class="message-box"><p>Caricamento del carrello da XML tramite AJAX...</p></td></tr>'
  );

  $.ajax({
    type: 'GET',
    url: urlXml,
    dataType: 'xml',
    cache: false,
    success: function (xmlDoc) {
      // 1-2. Legge il file XML e individua gli elementi
      elementiCarrello = estraiElementiCarrello(xmlDoc);

      // 3. Crea dinamicamente le righe della tabella carrello
      renderizzaCarrello();

      // 4-5. Calcola il totale di ciascun elemento e il totale complessivo
      aggiornaTotali();
    },
    error: function (xhr, status, error) {
      console.error('Errore durante il caricamento del carrello XML:', status, error);
      $('#contenitore-carrello').html(
        '<div class="message-box">' +
        '  <svg class="msg-icon-svg" viewBox="0 0 24 24" aria-hidden="true">' +
        '    <circle cx="12" cy="12" r="10"></circle>' +
        '    <line x1="12" y1="8" x2="12" y2="12"></line>' +
        '    <line x1="12" y1="16" x2="12.01" y2="16"></line>' +
        '  </svg>' +
        '  <h3>Errore nel caricamento del carrello</h3>' +
        '  <p>Impossibile leggere il file XML: <code>' + escapeHtml(urlXml) + '</code>. ' +
        'Assicurati che l\'applicazione sia eseguita tramite un server web locale (protocollo HTTP).</p>' +
        '</div>'
      );
    }
  });
}

/**
 * Estrae gli elementi del carrello dal documento XML parsato.
 * Requisito Sezione 4.1
 * (Responsabilità specifica: parsing del carrello XML)
 * @param {XMLDocument} xmlDoc
 * @returns {Array<Object>} Lista elementi del carrello
 */
function estraiElementiCarrello(xmlDoc) {
  var items = [];

  $(xmlDoc).find('elemento').each(function () {
    var $el = $(this);
    var item = {
      idProdotto: $el.find('idProdotto').text().trim(),
      nome: $el.find('nome').text().trim(),
      prezzoUnitario: parseFloat($el.find('prezzoUnitario').text().trim()),
      quantita: parseInt($el.find('quantita').text().trim(), 10),
      immagine: $el.find('immagine').text().trim()
    };
    items.push(item);
  });

  return items;
}

/**
 * Crea dinamicamente le righe della tabella del carrello.
 * Requisiti: Sezioni 4, 4.2 e 4.3
 */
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
      '<tr id="riga-carrello-' + item.idProdotto + '">' +
      '  <td>' +
      '    <div class="cart-product-cell">' +
      '      <img src="' + item.immagine + '" alt="' + escapeHtml(item.nome) + '" class="cart-item-img">' +
      '      <div>' +
      '        <div class="cart-item-title">' + escapeHtml(item.nome) + '</div>' +
      '        <div class="cart-item-id">ID: #' + item.idProdotto + '</div>' +
      '      </div>' +
      '    </div>' +
      '  </td>' +
      '  <td>' +
      '    <span class="cart-unit-price">' + item.prezzoUnitario.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td>' +
      '    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">' +
      '      <div class="qty-controller">' +
      '        <button type="button" class="qty-btn" onclick="cambiaQuantitaDelta(\'' + item.idProdotto + '\', -1)" title="Diminuisci quantità">&minus;</button>' +
      '        <input type="number" id="input-qty-' + item.idProdotto + '" class="qty-input" value="' + item.quantita + '" min="1" max="99">' +
      '        <button type="button" class="qty-btn" onclick="cambiaQuantitaDelta(\'' + item.idProdotto + '\', 1)" title="Aumenta quantità">&plus;</button>' +
      '      </div>' +
      '      <button type="button" class="btn-update-qty" onclick="confermaModificaQuantitaInput(\'' + item.idProdotto + '\')" title="Applica nuova quantità">' +
      '        Aggiorna quantità' +
      '      </button>' +
      '    </div>' +
      '  </td>' +
      '  <td>' +
      '    <span class="cart-subtotal" id="subtotale-' + item.idProdotto + '">' + totaleParziale.toFixed(2) + ' €</span>' +
      '  </td>' +
      '  <td>' +
      '    <button type="button" class="btn btn-danger" onclick="rimuoviProdotto(\'' + item.idProdotto + '\')" title="Rimuovi prodotto dal carrello">' +
      '      Rimuovi' +
      '    </button>' +
      '  </td>' +
      '</tr>';

    $tbody.append(rigaHtml);
  });
}

/**
 * Modifica la quantità tramite pulsanti + o − (delta numerico).
 * Requisito: Sezione 4.3
 * @param {string} idProdotto ID dell'elemento
 * @param {number} delta Variazione (+1 o -1)
 */
function cambiaQuantitaDelta(idProdotto, delta) {
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });

  if (!item) return;

  var nuovaQuantita = item.quantita + delta;
  if (nuovaQuantita < 1) {
    if (confirm('Vuoi rimuovere "' + item.nome + '" dal carrello?')) {
      rimuoviProdotto(idProdotto);
    }
    return;
  }

  applicaModificaQuantita(item, nuovaQuantita);
}

/**
 * Legge e applica la modifica della quantità digitata manualmente nel campo numerico.
 * Requisito: Sezione 4.3 - pulsante "Aggiorna quantità"
 * @param {string} idProdotto ID dell'elemento
 */
function confermaModificaQuantitaInput(idProdotto) {
  var item = elementiCarrello.find(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });

  if (!item) return;

  var inputVal = parseInt($('#input-qty-' + idProdotto).val(), 10);
  if (isNaN(inputVal) || inputVal < 1) {
    alert('Inserisci una quantità valida (minimo 1).');
    $('#input-qty-' + idProdotto).val(item.quantita);
    return;
  }

  applicaModificaQuantita(item, inputVal);
}

/**
 * Applica la modifica della quantità, emette la notifica alert()
 * e ricalcola i totali sul lato client in base alla nuova quantità.
 * Requisito Sezione 4.3:
 * "Quando l'utente modifica la quantità, dovrà essere mostrato un alert().
 *  È comunque richiesto che il totale visualizzato nella pagina possa essere
 *  ricalcolato lato client in base alla nuova quantità."
 * 
 * @param {Object} item Elemento del carrello
 * @param {number} nuovaQuantita Nuova quantità
 */
function applicaModificaQuantita(item, nuovaQuantita) {
  item.quantita = nuovaQuantita;

  // Aggiorna valore nel campo numerico DOM
  $('#input-qty-' + item.idProdotto).val(nuovaQuantita);

  // Calcola e aggiorna totale parziale elemento (prezzoUnitario * quantita)
  var nuovoTotaleParziale = item.prezzoUnitario * item.quantita;
  $('#subtotale-' + item.idProdotto).text(nuovoTotaleParziale.toFixed(2) + ' €');

  // Ricalcola il totale complessivo lato client
  aggiornaTotali();

  // Requisito esplicito Sezione 4.3: notifica mediante alert()
  alert(
    'Quantità modificata per il prodotto: ' + item.nome + '\n' +
    'Nuova quantità: ' + nuovaQuantita + '\n' +
    'Totale parziale: ' + nuovoTotaleParziale.toFixed(2) + ' €'
  );
}

/**
 * Rimuove un elemento dal carrello.
 * Requisito Sezione 4.4:
 * "Ogni elemento del carrello dovrà avere un pulsante per la rimozione.
 *  Al click sul pulsante dovrà essere mostrato un messaggio mediante alert().
 *  La rimozione lato client potrà eliminare immediatamente l'elemento dalla pagina
 *  e aggiornare il totale."
 * 
 * @param {string} idProdotto ID del prodotto da rimuovere
 */
function rimuoviProdotto(idProdotto) {
  var itemIndex = elementiCarrello.findIndex(function (el) {
    return String(el.idProdotto) === String(idProdotto);
  });

  if (itemIndex === -1) return;

  var itemRimosso = elementiCarrello[itemIndex];

  // Requisito esplicito Sezione 4.4: notifica mediante alert()
  alert(
    'Prodotto rimosso dal carrello:\n\n' +
    'Nome: ' + itemRimosso.nome + '\n' +
    'ID: ' + itemRimosso.idProdotto
  );

  // Aggiornamento immediato dello stato in memoria (evita bug da indice obsoleto
  // in caso di rimozioni rapide multiple durante l'animazione fadeOut)
  elementiCarrello = elementiCarrello.filter(function (el) {
    return String(el.idProdotto) !== String(idProdotto);
  });

  // Aggiornamento immediato del totale complessivo lato client
  aggiornaTotali();

  // Rimozione visiva dal DOM con transizione fluida
  $('#riga-carrello-' + idProdotto).fadeOut(250, function () {
    $(this).remove();
    if (elementiCarrello.length === 0) {
      mostraCarrelloVuoto();
    }
  });
}

/**
 * Calcola il totale complessivo e aggiorna tutti i campi numerici nell'interfaccia.
 * Requisito: Sezione 4.2
 */
function aggiornaTotali() {
  var totaleComplessivo = 0;
  var totaleArticoli = 0;

  $.each(elementiCarrello, function (index, item) {
    totaleComplessivo += item.prezzoUnitario * item.quantita;
    totaleArticoli += item.quantita;
  });

  // Aggiornamento DOM
  $('#subtotale-complessivo').text(totaleComplessivo.toFixed(2) + ' €');
  $('#totale-complessivo').text(totaleComplessivo.toFixed(2) + ' €');
  $('#badge-carrello').text(totaleArticoli);
  $('#contatore-elementi-carrello').text(totaleArticoli + ' articoli presenti nel carrello');
}

/**
 * Visualizza lo stato di carrello vuoto
 */
function mostraCarrelloVuoto() {
  $('#sezione-carrello-pieno').hide();
  $('#sezione-carrello-vuoto').fadeIn(200);
  $('#badge-carrello').text('0');
  $('#contatore-elementi-carrello').text('0 articoli');
}

/**
 * Simula il completamento del checkout
 */
function simulaCheckout() {
  if (elementiCarrello.length === 0) {
    alert('Il carrello è vuoto!');
    return;
  }
  var totale = $('#totale-complessivo').text();
  alert(
    'Simulazione Ordine completata!\n\n' +
    'Numero prodotti: ' + elementiCarrello.length + '\n' +
    'Totale complessivo: ' + totale + '\n\n' +
    'Grazie per aver acquistato su shoppingrao.it!'
  );
}

/**
 * Utility di escape per prevenire problemi con caratteri speciali in stringhe HTML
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
