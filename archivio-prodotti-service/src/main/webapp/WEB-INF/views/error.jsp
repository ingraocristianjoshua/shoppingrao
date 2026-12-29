<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="it">
<head>
  <meta charset="UTF-8">
  <title>Errore - Archivio Prodotti</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin.css">
</head>
<body>
  <div class="login-wrapper">
    <div class="card login-card" style="text-align: center;">
      <h1>Si è verificato un errore</h1>
      <p class="subtitle">
        Codice stato: <strong><c:out value="${requestScope['jakarta.servlet.error.status_code']}" /></strong>
      </p>
      <a href="${pageContext.request.contextPath}/admin/prodotti" class="btn btn-primary">Torna all'area Admin</a>
    </div>
  </div>
</body>
</html>
