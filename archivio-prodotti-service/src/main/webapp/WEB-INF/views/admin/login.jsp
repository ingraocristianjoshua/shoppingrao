<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="it">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Admin Login - shoppingrao.it</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin.css?v=2.1">
</head>
<body>
  <div class="login-wrapper">
    <div class="card login-card">
      <p class="brand" style="margin-bottom: 0.75rem;">shoppingrao<span>.it</span> &middot; Archivio Prodotti</p>
      <h1>Accesso Amministrazione</h1>
      <p class="subtitle">Inserisci le credenziali configurate per gestire il catalogo prodotti.</p>

      <c:if test="${not empty errore}">
        <div class="alert alert-error"><c:out value="${errore}" /></div>
      </c:if>
      <c:if test="${param.logout == '1'}">
        <div class="alert alert-success">Disconnessione effettuata. Sessione invalidata correttamente.</div>
      </c:if>

      <form method="post" action="${pageContext.request.contextPath}/admin/login">
        <div class="form-group">
          <label for="username">Username</label>
          <input type="text" id="username" name="username" required autocomplete="username"
                 value="<c:out value='${usernameInserito}' />">
        </div>
        <div class="form-group">
          <label for="password">Password</label>
          <input type="password" id="password" name="password" required autocomplete="current-password">
        </div>
        <button type="submit" class="btn btn-primary" style="width: 100%; padding: 0.75rem;">Accedi</button>
      </form>
    </div>
  </div>
</body>
</html>
