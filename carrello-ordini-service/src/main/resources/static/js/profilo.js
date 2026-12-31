$(document).ready(function () {
  caricaProfilo();

  $('#profilo-form').on('submit', function (e) {
    e.preventDefault();
    $('#profilo-error, #profilo-success').hide();

    var payload = {
      nomeCompleto: $('#prof-nome').val().trim(),
      email: $('#prof-email').val().trim(),
      passwordAttuale: $('#prof-pwd-attuale').val(),
      nuovaPassword: $('#prof-pwd-nuova').val()
    };

    var $btn = $('#btn-salva-profilo');
    $btn.prop('disabled', true);

    $.ajax({
      type: 'PUT',
      url: PROFILO_API_URL,
      contentType: 'application/json',
      data: JSON.stringify(payload),
      dataType: 'json',
      success: function (utente) {
        popolaCampiProfilo(utente);
        $('#prof-pwd-attuale, #prof-pwd-nuova').val('');
        $('#profilo-success').text('Profilo aggiornato con successo!').show();
        mostraToast('Profilo salvato.', 'success');
      },
      error: function (xhr) {
        if (xhr && xhr.status === 401) {
          window.location.href = 'login.html';
          return;
        }
        var msg = estraiMessaggioErroreXml(xhr, 'Impossibile aggiornare il profilo.');
        $('#profilo-error').text(msg).show();
      },
      complete: function () {
        $btn.prop('disabled', false);
      }
    });
  });
});

function caricaProfilo() {
  $.ajax({
    type: 'GET',
    url: PROFILO_API_URL,
    dataType: 'json',
    cache: false,
    success: function (utente) {
      popolaCampiProfilo(utente);
    },
    error: function (xhr) {
      if (xhr && xhr.status === 401) {
        window.location.href = 'login.html';
        return;
      }
      $('#profilo-error').text(estraiMessaggioErroreXml(xhr, 'Errore caricamento profilo.')).show();
    }
  });
}

function popolaCampiProfilo(utente) {
  $('#prof-username').val(utente.username || '');
  $('#prof-ruolo').val((utente.ruolo || '') + ' (' + (utente.attivo ? 'Attivo' : 'Disabilitato') + ')');
  $('#prof-nome').val(utente.nomeCompleto || '');
  $('#prof-email').val(utente.email || '');
}
