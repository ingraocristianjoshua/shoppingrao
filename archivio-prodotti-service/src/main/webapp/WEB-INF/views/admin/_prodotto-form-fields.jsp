<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<div class="form-grid">
  <div class="form-group">
    <label for="categoria">Categoria *</label>
    <select id="categoria" name="categoria" required>
      <option value="elettronica" ${prodotto.categoria == 'elettronica' ? 'selected' : ''}>Elettronica</option>
      <option value="libri" ${prodotto.categoria == 'libri' ? 'selected' : ''}>Libri</option>
      <option value="abbigliamento" ${prodotto.categoria == 'abbigliamento' ? 'selected' : ''}>Abbigliamento</option>
    </select>
  </div>

  <div class="form-group">
    <label for="marca">Marca / Editore *</label>
    <input type="text" id="marca" name="marca" required value="<c:out value='${prodotto.marca}' />">
  </div>

  <div class="form-group full">
    <label for="nome">Nome Prodotto *</label>
    <input type="text" id="nome" name="nome" required value="<c:out value='${prodotto.nome}' />">
  </div>

  <div class="form-group full">
    <label for="descrizione">Descrizione *</label>
    <textarea id="descrizione" name="descrizione" rows="3" required><c:out value="${prodotto.descrizione}" /></textarea>
  </div>

  <div class="form-group">
    <label for="prezzo">Prezzo (&euro;) *</label>
    <input type="number" id="prezzo" name="prezzo" step="0.01" min="0" required value="<c:out value='${prodotto.prezzo}' />">
  </div>

  <div class="form-group">
    <label for="disponibilita">Disponibilità *</label>
    <select id="disponibilita" name="disponibilita" required>
      <option value="Disponibile" ${prodotto.disponibilita == 'Disponibile' ? 'selected' : ''}>Disponibile</option>
      <option value="In esaurimento" ${prodotto.disponibilita == 'In esaurimento' ? 'selected' : ''}>In esaurimento</option>
      <option value="Non disponibile" ${prodotto.disponibilita == 'Non disponibile' ? 'selected' : ''}>Non disponibile</option>
    </select>
  </div>

  <div class="form-group full">
    <label for="immagine">Percorso Immagine *</label>
    <input type="text" id="immagine" name="immagine" required placeholder="immagini/smartphone.png"
           value="<c:out value='${prodotto.immagine}' />">
  </div>

  <div class="form-group">
    <label for="sku">SKU (campo interno non esportato XML)</label>
    <input type="text" id="sku" name="sku" value="<c:out value='${prodotto.sku}' />">
  </div>

  <div class="form-group">
    <label for="quantitaStock">Quantità Stock (campo interno non esportato XML)</label>
    <input type="number" id="quantitaStock" name="quantitaStock" min="0"
           value="<c:out value='${empty prodotto.quantitaStock ? 10 : prodotto.quantitaStock}' />">
  </div>

  <div class="form-group full">
    <label for="noteInterne">Note Interne (campo interno non esportato XML)</label>
    <textarea id="noteInterne" name="noteInterne" rows="2"><c:out value="${prodotto.noteInterne}" /></textarea>
  </div>

  <div class="form-group full">
    <div class="checkbox-row">
      <input type="checkbox" id="attivo" name="attivo" value="true" ${prodotto.attivo ? 'checked' : ''}>
      <label for="attivo" style="text-transform: none; font-size: 0.9rem; color: var(--text-primary);">
        Prodotto attivo e visibile nelle risposte XML pubbliche
      </label>
    </div>
  </div>
</div>
