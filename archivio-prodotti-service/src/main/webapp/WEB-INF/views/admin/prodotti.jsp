<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="it">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Gestione Archivio Prodotti - Admin</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin.css">
</head>
<body>
  <header class="topbar">
    <div class="brand">shoppingrao<span>.it</span> &middot; Admin Archivio Prodotti</div>
    <div class="topbar-actions">
      <span style="font-size: 0.85rem; color: var(--text-secondary);">
        Utente: <strong><c:out value="${sessionScope.adminUsername}" /></strong>
      </span>
      <c:url var="testApiUrl" value="/api/prodotti">
        <c:if test="${not empty categoriaSelezionata}">
          <c:param name="categoria" value="${categoriaSelezionata}" />
        </c:if>
      </c:url>
      <a class="btn btn-secondary" href="${testApiUrl}" target="_blank">Test API XML</a>
      <a class="btn btn-danger" href="${pageContext.request.contextPath}/admin/logout">Logout</a>
    </div>
  </header>

  <main class="container">
    <c:if test="${param.msg == 'created'}">
      <div class="alert alert-success">Prodotto caricato correttamente nel database.</div>
    </c:if>
    <c:if test="${param.msg == 'updated'}">
      <div class="alert alert-success">Prodotto aggiornato correttamente.</div>
    </c:if>
    <c:if test="${param.msg == 'deleted'}">
      <div class="alert alert-success">Prodotto eliminato dal database.</div>
    </c:if>
    <c:if test="${param.msg == 'activated'}">
      <div class="alert alert-success">Prodotto attivato e reso nuovamente visibile nelle API XML.</div>
    </c:if>
    <c:if test="${param.msg == 'deactivated'}">
      <div class="alert alert-success">Prodotto disattivato (nascosto dalle API XML, ordinabile ripristinandolo).</div>
    </c:if>
    <c:if test="${param.err == 'not_found'}">
      <div class="alert alert-error">Prodotto richiesto non trovato.</div>
    </c:if>
    <c:if test="${param.err == 'invalid_id'}">
      <div class="alert alert-error">ID prodotto non valido.</div>
    </c:if>
    <c:if test="${param.err == 'db_error' or not empty errore}">
      <div class="alert alert-error"><c:out value="${empty errore ? 'Errore durante operazione sul database.' : errore}" /></div>
    </c:if>

    <div class="card">
      <div class="toolbar">
        <div>
          <h1>Catalogo Prodotti</h1>
          <p class="subtitle" style="margin-bottom: 0;">
            <span id="admin-count"><c:out value="${prodotti.size()}" /> prodotti</span> &middot;
            Carica, modifica, attiva/disattiva o elimina gli articoli serviti via XML.
          </p>
        </div>

        <div class="filter-form">
          <div class="admin-search-field">
            <svg class="admin-search-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="7"></circle>
              <path d="m20 20-4-4"></path>
            </svg>
            <input type="search" id="admin-search" class="admin-search-input" placeholder="Cerca nome, marca o SKU..."
                   aria-label="Cerca prodotti per nome, marca o SKU" autocomplete="off">
          </div>
          <form method="get" action="${pageContext.request.contextPath}/admin/prodotti" style="display:flex; gap:0.5rem;">
            <select name="categoria" onchange="this.form.submit()">
              <option value="">Tutte le categorie</option>
              <option value="elettronica" ${categoriaSelezionata == 'elettronica' ? 'selected' : ''}>Elettronica</option>
              <option value="libri" ${categoriaSelezionata == 'libri' ? 'selected' : ''}>Libri</option>
              <option value="abbigliamento" ${categoriaSelezionata == 'abbigliamento' ? 'selected' : ''}>Abbigliamento</option>
            </select>
          </form>
          <a href="${pageContext.request.contextPath}/admin/prodotti/nuovo${empty categoriaSelezionata ? '' : '?categoria='.concat(categoriaSelezionata)}" class="btn btn-primary">+ Nuovo Prodotto</a>
        </div>
      </div>

      <div class="table-wrap">
        <table id="admin-prodotti-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Categoria</th>
              <th>Nome / Marca</th>
              <th>Prezzo</th>
              <th>Disponibilità</th>
              <th>SKU / Stock (Interni)</th>
              <th>Stato</th>
              <th>Azioni</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="p" items="${prodotti}">
              <tr class="js-product-row"
                  data-search="<c:out value='${p.nome} ${p.marca} ${p.sku}' />">
                <td data-label="ID">#<c:out value="${p.id}" /></td>
                <td data-label="Categoria"><span class="pill"><c:out value="${p.categoria}" /></span></td>
                <td data-label="Nome / Marca">
                  <strong><c:out value="${p.nome}" /></strong><br>
                  <span style="font-size: 0.8rem; color: var(--text-secondary);"><c:out value="${p.marca}" /></span>
                </td>
                <td data-label="Prezzo"><c:out value="${p.prezzo}" /> &euro;</td>
                <td data-label="Disponibilità"><c:out value="${p.disponibilita}" /></td>
                <td data-label="SKU / Stock">
                  <span style="font-size: 0.8rem;"><c:out value="${empty p.sku ? '-' : p.sku}" /></span><br>
                  <c:choose>
                    <c:when test="${p.quantitaStock == 0}">
                      <span class="pill pill-danger">Stock: 0</span>
                    </c:when>
                    <c:when test="${p.quantitaStock <= 5}">
                      <span class="pill pill-warning">Stock basso: <c:out value="${p.quantitaStock}" /></span>
                    </c:when>
                    <c:otherwise>
                      <span style="font-size: 0.78rem; color: var(--text-secondary);">Stock: <c:out value="${p.quantitaStock}" /></span>
                    </c:otherwise>
                  </c:choose>
                </td>
                <td data-label="Stato">
                  <span class="pill ${p.attivo ? '' : 'pill-muted'}">${p.attivo ? 'Attivo' : 'Disattivo'}</span>
                </td>
                <td data-label="Azioni" class="actions-column">
                  <div class="actions-cell">
                    <a class="btn btn-secondary"
                       href="${pageContext.request.contextPath}/admin/prodotti/modifica?id=${p.id}${empty categoriaSelezionata ? '' : '&categoria='.concat(categoriaSelezionata)}">Modifica</a>
                    <form method="post" action="${pageContext.request.contextPath}/admin/prodotti/toggle">
                      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                      <input type="hidden" name="categoriaFiltro" value="<c:out value='${categoriaSelezionata}' />">
                      <input type="hidden" name="id" value="${p.id}">
                      <input type="hidden" name="attivo" value="${!p.attivo}">
                      <button type="submit" class="btn btn-secondary">${p.attivo ? 'Disattiva' : 'Attiva'}</button>
                    </form>
                    <form method="post" action="${pageContext.request.contextPath}/admin/prodotti/elimina" class="js-delete-form">
                      <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
                      <input type="hidden" name="categoriaFiltro" value="<c:out value='${categoriaSelezionata}' />">
                      <input type="hidden" name="id" value="${p.id}">
                      <button type="button" class="btn btn-danger js-open-delete-modal"
                              data-nome="<c:out value='${p.nome}' />">Elimina</button>
                    </form>
                  </div>
                </td>
              </tr>
            </c:forEach>
            <c:if test="${empty prodotti}">
              <tr>
                <td colspan="8" class="empty-row">
                  Nessun prodotto presente per il filtro selezionato.
                </td>
              </tr>
            </c:if>
          </tbody>
        </table>
      </div>
    </div>
  </main>

  <div id="delete-modal" class="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="delete-modal-title">
    <div class="modal-dialog">
      <h2 id="delete-modal-title">Conferma eliminazione</h2>
      <p id="delete-modal-text">Vuoi eliminare definitivamente questo prodotto dal database?</p>
      <p style="margin-top: 0.6rem; font-size: 0.84rem;">
        Suggerimento: per nascondere temporaneamente un articolo preservando il riordino dallo storico ordini, puoi usare il pulsante <strong>Disattiva</strong>.
      </p>
      <div class="form-actions">
        <button type="button" class="btn btn-secondary" id="delete-modal-cancel">Annulla</button>
        <button type="button" class="btn btn-danger" id="delete-modal-confirm">Elimina definitivamente</button>
      </div>
    </div>
  </div>

  <script>
    (function () {
      var modal = document.getElementById('delete-modal');
      var textEl = document.getElementById('delete-modal-text');
      var cancelBtn = document.getElementById('delete-modal-cancel');
      var confirmBtn = document.getElementById('delete-modal-confirm');
      var searchInput = document.getElementById('admin-search');
      var countEl = document.getElementById('admin-count');
      var rows = Array.prototype.slice.call(document.querySelectorAll('.js-product-row'));
      var pendingForm = null;

      function closeModal() {
        modal.classList.remove('active');
        document.body.classList.remove('modal-open');
        pendingForm = null;
      }

      document.querySelectorAll('.js-open-delete-modal').forEach(function (btn) {
        btn.addEventListener('click', function () {
          pendingForm = btn.closest('form');
          var nome = btn.getAttribute('data-nome') || 'questo prodotto';
          textEl.textContent = 'Vuoi eliminare definitivamente "' + nome + '" dal database?';
          modal.classList.add('active');
          document.body.classList.add('modal-open');
        });
      });

      cancelBtn.addEventListener('click', closeModal);
      confirmBtn.addEventListener('click', function () {
        if (pendingForm) {
          pendingForm.submit();
        }
      });
      modal.addEventListener('click', function (e) {
        if (e.target === modal) closeModal();
      });
      document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && modal.classList.contains('active')) closeModal();
      });

      if (searchInput && countEl) {
        searchInput.addEventListener('input', function () {
          var q = (searchInput.value || '').toLowerCase().trim();
          var visible = 0;
          rows.forEach(function (row) {
            var haystack = (row.getAttribute('data-search') || '').toLowerCase();
            var match = !q || haystack.indexOf(q) !== -1;
            row.style.display = match ? '' : 'none';
            if (match) visible++;
          });
          countEl.textContent = visible + ' prodotti';
        });
      }
    })();
  </script>
</body>
</html>
