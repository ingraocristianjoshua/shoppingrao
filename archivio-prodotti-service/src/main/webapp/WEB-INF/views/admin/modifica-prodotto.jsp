<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="it">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Modifica Prodotto - Admin</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin.css?v=2.1">
</head>
<body>
  <header class="topbar">
    <div class="brand">shoppingrao<span>.it</span> &middot; Admin Archivio Prodotti</div>
    <div class="topbar-actions">
      <a class="btn btn-secondary" href="${pageContext.request.contextPath}/admin/prodotti<c:out value="${empty categoriaFiltro ? '' : '?categoria='.concat(categoriaFiltro)}" />">&larr; Torna alla lista</a>
      <a class="btn btn-danger" href="${pageContext.request.contextPath}/admin/logout">Logout</a>
    </div>
  </header>

  <main class="container">
    <div class="card">
      <h1>Modifica Prodotto #<c:out value="${prodotto.id}" /></h1>
      <p class="subtitle">Aggiorna i dati del prodotto.</p>

      <c:if test="${not empty errore}">
        <div class="alert alert-error"><c:out value="${errore}" /></div>
      </c:if>

      <form method="post" action="${pageContext.request.contextPath}/admin/prodotti/modifica">
        <input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}' />">
        <input type="hidden" name="categoriaFiltro" value="<c:out value='${categoriaFiltro}' />">
        <input type="hidden" name="dataAggiornamento" value="<c:out value='${prodotto.dataAggiornamento}' />">
        <input type="hidden" name="id" value="<c:out value='${prodotto.id}' />">
        <jsp:include page="_prodotto-form-fields.jsp" />
        <div class="form-actions">
          <a href="${pageContext.request.contextPath}/admin/prodotti<c:out value="${empty categoriaFiltro ? '' : '?categoria='.concat(categoriaFiltro)}" />" class="btn btn-secondary">Annulla</a>
          <button type="submit" class="btn btn-primary">Aggiorna Prodotto</button>
        </div>
      </form>
    </div>
  </main>
</body>
</html>
