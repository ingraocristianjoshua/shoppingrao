/**
 * ==============================================================================
 * WSDA A.A. 2026-27 - Secondo Rilascio
 * File: js/conferma.js
 * Descrizione: Popola il riepilogo dell'ordine confermato dopo il checkout
 *              e aggiorna il contatore del carrello nell'header.
 * ==============================================================================
 */

$(document).ready(function () {
  var params = new URLSearchParams(window.location.search);
  var idOrdine = params.get('idOrdine');
  var totale = params.get('totale');

  if (idOrdine) {
    $('#conferma-id-ordine').text('#' + idOrdine);
  }
  if (totale) {
    var num = parseFloat(totale);
    $('#conferma-totale').text((isNaN(num) ? totale : num.toFixed(2)) + ' €');
  }
  aggiornaBadgeCarrelloDaServer();
});
