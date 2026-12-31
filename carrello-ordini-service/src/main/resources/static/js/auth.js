$(document).ready(function () {
  $(document).on('auth:loaded', function (_e, utente) {
    if (utente && utente.authenticated) {
      window.location.href = utente.ruolo === 'ADMIN' ? 'admin.html' : 'index.html';
    }
  });

  var params = new URLSearchParams(window.location.search);
  if (params.get('registered') === '1') {
    $('#auth-success').text('Registrazione completata! Ora puoi accedere con le tue credenziali.').show();
  }
  if (params.get('error') === 'disabled') {
    $('#auth-error').text('Il tuo account è stato disabilitato o rimosso.').show();
  }

  $('#login-form').on('submit', function (e) {
    e.preventDefault();
    $('#auth-error, #auth-success').hide();

    var username = $('#login-username').val().trim();
    var password = $('#login-password').val();

    if (!username || !password) {
      $('#auth-error').text('Inserisci username e password.').show();
      return;
    }

    var $btn = $('#btn-login-submit');
    $btn.prop('disabled', true);

    $.ajax({
      type: 'POST',
      url: AUTH_API_BASE + '/login',
      contentType: 'application/json',
      data: JSON.stringify({ username: username, password: password }),
      dataType: 'json',
      success: function (utente) {
        if (utente && utente.ruolo === 'ADMIN') {
          window.location.href = 'admin.html';
        } else {
          window.location.href = 'index.html';
        }
      },
      error: function (xhr) {
        var msg = estraiMessaggioErroreXml(xhr, 'Credenziali non valide.');
        $('#auth-error').text(msg).show();
      },
      complete: function () {
        $btn.prop('disabled', false);
      }
    });
  });

  $('#register-form').on('submit', function (e) {
    e.preventDefault();
    $('#auth-error, #auth-success').hide();

    var nomeCompleto = $('#reg-nome').val().trim();
    var username = $('#reg-username').val().trim();
    var email = $('#reg-email').val().trim();
    var password = $('#reg-password').val();
    var conferma = $('#reg-password-confirm').val();

    if (password !== conferma) {
      $('#auth-error').text('Le password non coincidono.').show();
      return;
    }

    var $btn = $('#btn-register-submit');
    $btn.prop('disabled', true);

    $.ajax({
      type: 'POST',
      url: AUTH_API_BASE + '/register',
      contentType: 'application/json',
      data: JSON.stringify({
        nomeCompleto: nomeCompleto,
        username: username,
        email: email,
        password: password
      }),
      dataType: 'json',
      success: function () {
        window.location.href = 'login.html?registered=1';
      },
      error: function (xhr) {
        var msg = estraiMessaggioErroreXml(xhr, 'Errore durante la registrazione.');
        $('#auth-error').text(msg).show();
      },
      complete: function () {
        $btn.prop('disabled', false);
      }
    });
  });
});
