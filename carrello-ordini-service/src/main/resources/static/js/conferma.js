/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio
 * File: js/conferma.js
 * Descrizione: Recupera i dati autorevoli dell'ordine confermato dal backend XML
 *              (GET /api/ordini/{idOrdine}) e aggiorna il contatore del carrello.
 * ==============================================================================
 */

$(document).ready(function () {
  var params = new URLSearchParams(window.location.search);
  var idOrdine = params.get('idOrdine');

  if (idOrdine) {
    $('#conferma-id-ordine').text('#' + idOrdine);
    $.ajax({
      type: 'GET',
      url: ORDINI_API_URL + '/' + encodeURIComponent(idOrdine),
      dataType: 'xml',
      cache: false,
      success: function (xmlDoc) {
        var idReale = $(xmlDoc).children('ordine').children('idOrdine').text().trim();
        var totaleReale = $(xmlDoc).children('ordine').children('totaleComplessivo').text().trim();
        if (idReale) {
          $('#conferma-id-ordine').text('#' + idReale);
        }
        var num = parseFloat(totaleReale);
        $('#conferma-totale').text((isNaN(num) ? '0.00' : num.toFixed(2)) + ' €');
      },
      error: function (xhr) {
        $('#conferma-totale').text('Non disponibile');
        mostraToast(
          estraiMessaggioErroreXml(xhr, 'Impossibile recuperare il riepilogo dell\'ordine dal server.'),
          'error'
        );
      }
    });
  } else {
    $('#conferma-totale').text('Non disponibile');
    mostraToast('Numero ordine mancante nell\'URL.', 'error');
  }

  aggiornaBadgeCarrelloDaServer();
});
