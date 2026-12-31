var utenteDaEliminare = null;

$(document).ready(function () {
  caricaUtentiAdmin();

  $('#btn-aggiorna-utenti').on('click', function () {
    caricaUtentiAdmin();
  });

  $('#btn-chiudi-modale-admin, #btn-annulla-admin').on('click', chiudiModaleAdmin);
  $('#modale-conferma-admin').on('click', function (e) {
    if (e.target === this) chiudiModaleAdmin();
  });
  $(document).on('keydown', function (e) {
    if ((e.key === 'Escape' || e.keyCode === 27) && $('#modale-conferma-admin').hasClass('active')) {
      chiudiModaleAdmin();
    }
  });

  $('#btn-conferma-admin').on('click', function () {
    if (!utenteDaEliminare) return;
    var target = utenteDaEliminare;
    chiudiModaleAdmin();

    $.ajax({
      type: 'DELETE',
      url: ADMIN_UTENTI_API_URL + '/' + target.id,
      dataType: 'json',
      success: function () {
        mostraToast('Account "' + target.username + '" eliminato.', 'success');
        caricaUtentiAdmin();
      },
      error: function (xhr) {
        mostraToast(estraiMessaggioErroreXml(xhr, 'Impossibile eliminare l\'account.'), 'error');
      }
    });
  });

  $(document).on('click', '.js-toggle-stato', function () {
    var id = $(this).data('id');
    var attiva = $(this).data('attiva') === true || $(this).data('attiva') === 'true';
    var endpoint = ADMIN_UTENTI_API_URL + '/' + id + (attiva ? '/abilita' : '/disabilita');

    $.ajax({
      type: 'PATCH',
      url: endpoint,
      dataType: 'json',
      success: function (utente) {
        mostraToast(
          'Account "' + utente.username + '" ' + (utente.attivo ? 'riattivato' : 'disabilitato') + '.',
          'success'
        );
        caricaUtentiAdmin();
      },
      error: function (xhr) {
        mostraToast(estraiMessaggioErroreXml(xhr, 'Operazione non riuscita.'), 'error');
      }
    });
  });

  $(document).on('click', '.js-elimina-utente', function () {
    var id = $(this).data('id');
    var username = $(this).data('username');
    utenteDaEliminare = { id: id, username: username };
    $('#modal-admin-testo').text(
      'Confermi la cancellazione definitiva dell\'account "' + username + '"? Verranno eliminati anche il relativo carrello e storico ordini.'
    );
    var $modal = $('#modale-conferma-admin');
    $('body').addClass('modal-open');
    $modal.css('display', 'flex');
    setTimeout(function () {
      $modal.addClass('active');
    }, 10);
  });
});

function chiudiModaleAdmin() {
  utenteDaEliminare = null;
  var $modal = $('#modale-conferma-admin');
  $modal.removeClass('active');
  $('body').removeClass('modal-open');
  setTimeout(function () {
    if (!$modal.hasClass('active')) {
      $modal.css('display', 'none');
    }
  }, 220);
}

function caricaUtentiAdmin() {
  $('#admin-error').hide();
  $.ajax({
    type: 'GET',
    url: ADMIN_UTENTI_API_URL,
    dataType: 'json',
    cache: false,
    success: function (utenti) {
      renderTabellaUtenti(utenti || []);
    },
    error: function (xhr) {
      if (xhr && xhr.status === 401) {
        window.location.href = 'login.html';
        return;
      }
      var msg = estraiMessaggioErroreXml(xhr, 'Accesso negato o errore nel caricamento utenti.');
      $('#admin-error').text(msg).show();
      $('#admin-table-wrapper').hide();
    }
  });
}

function renderTabellaUtenti(utenti) {
  var $tbody = $('#admin-utenti-tbody');
  $tbody.empty();

  $('#contatore-utenti-admin').text(utenti.length + ' account ordinari registrati');

  if (utenti.length === 0) {
    $('#admin-table-wrapper').hide();
    $('#admin-nessun-utente').show();
    return;
  }

  $('#admin-nessun-utente').hide();
  $('#admin-table-wrapper').show();

  utenti.forEach(function (u) {
    var statoHtml = u.attivo
      ? '<span class="status-pill-active">Attivo</span>'
      : '<span class="status-pill-disabled">Disabilitato</span>';

    var toggleBtn = u.attivo
      ? '<button type="button" class="btn btn-warning btn-sm js-toggle-stato" data-id="' + u.id + '" data-attiva="false">Disabilita</button>'
      : '<button type="button" class="btn btn-secondary btn-sm js-toggle-stato" data-id="' + u.id + '" data-attiva="true">Abilita</button>';

    var deleteBtn = '<button type="button" class="btn btn-danger btn-sm js-elimina-utente" data-id="' + u.id + '" data-username="' + escapeHtml(u.username) + '">Elimina</button>';

    $tbody.append(
      '<tr>' +
      '<td class="id-cell">#' + u.id + '</td>' +
      '<td><strong>' + escapeHtml(u.username) + '</strong></td>' +
      '<td>' + escapeHtml(u.nomeCompleto) + '</td>' +
      '<td>' + escapeHtml(u.email) + '</td>' +
      '<td class="status-cell">' + statoHtml + '</td>' +
      '<td class="admin-actions-cell">' + toggleBtn + deleteBtn + '</td>' +
      '</tr>'
    );
  });
}
