<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<section class="form-section" aria-labelledby="product-details-title">
  <div class="form-section-heading">
    <h2 id="product-details-title">Dati del prodotto</h2>
    <p>Informazioni visibili nel catalogo e nelle API pubbliche.</p>
  </div>
  <div class="form-group">
    <label for="categoria">Categoria *</label>
    <div class="custom-select-wrapper">
      <svg class="select-leading-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M4 6h16M4 12h16M4 18h10" stroke-linecap="round"></path>
      </svg>
      <select id="categoria" name="categoria" class="select-control has-leading-icon" required>
        <option value="elettronica" ${prodotto.categoria == 'elettronica' ? 'selected' : ''}>Elettronica</option>
        <option value="libri" ${prodotto.categoria == 'libri' ? 'selected' : ''}>Libri</option>
        <option value="abbigliamento" ${prodotto.categoria == 'abbigliamento' ? 'selected' : ''}>Abbigliamento</option>
      </select>
      <svg class="select-chevron-icon" viewBox="0 0 24 24" aria-hidden="true">
        <polyline points="6 9 12 15 18 9" stroke-linecap="round" stroke-linejoin="round"></polyline>
      </svg>
    </div>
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
    <div class="custom-select-wrapper">
      <select id="disponibilita" name="disponibilita" class="select-control" required>
        <option value="Disponibile" ${prodotto.disponibilita == 'Disponibile' ? 'selected' : ''}>Disponibile</option>
        <option value="In esaurimento" ${prodotto.disponibilita == 'In esaurimento' ? 'selected' : ''}>In esaurimento</option>
        <option value="Non disponibile" ${prodotto.disponibilita == 'Non disponibile' ? 'selected' : ''}>Non disponibile</option>
      </select>
      <svg class="select-chevron-icon" viewBox="0 0 24 24" aria-hidden="true">
        <polyline points="6 9 12 15 18 9" stroke-linecap="round" stroke-linejoin="round"></polyline>
      </svg>
    </div>
  </div>

  <div class="form-group full">
    <label for="immagine">Percorso Immagine *</label>
    <input type="text" id="immagine" name="immagine" required list="immagini-suggerite"
           placeholder="immagini/smartphone.png"
           value="<c:out value='${prodotto.immagine}' />">
    <datalist id="immagini-suggerite">
      <option value="immagini/smartphone.png"></option>
      <option value="immagini/cuffie.png"></option>
      <option value="immagini/smartwatch.png"></option>
      <option value="immagini/laptop.png"></option>
      <option value="immagini/tablet.png"></option>
      <option value="immagini/speaker.png"></option>
      <option value="immagini/libro_cleancode.png"></option>
      <option value="immagini/libro_signoreanelli.png"></option>
      <option value="immagini/libro_1984.png"></option>
      <option value="immagini/libro_designpatterns.png"></option>
      <option value="immagini/libro_sapiens.png"></option>
      <option value="immagini/libro_piccoloprincipe.png"></option>
      <option value="immagini/giacca.png"></option>
      <option value="immagini/tshirt.png"></option>
      <option value="immagini/jeans.png"></option>
      <option value="immagini/felpa.png"></option>
      <option value="immagini/sneakers.png"></option>
      <option value="immagini/camicia.png"></option>
    </datalist>
    <span style="font-size: 0.78rem; color: var(--text-secondary);">
      Sono ammessi file locali in <code>immagini/</code> (.png, .jpg, .jpeg, .webp) oppure URL <code>https://</code>.
    </span>
    <div class="img-preview-box" id="img-preview-box" style="display: none;">
      <img id="img-preview" alt="Anteprima immagine">
      <span id="img-preview-status">Anteprima</span>
    </div>
  </div>

  <script>
    (function () {
      var input = document.getElementById('immagine');
      var box = document.getElementById('img-preview-box');
      var img = document.getElementById('img-preview');
      var status = document.getElementById('img-preview-status');
      var stockInput = document.getElementById('quantitaStock');
      var dispSelect = document.getElementById('disponibilita');

      function updatePreview() {
        var val = (input.value || '').trim();
        if (val.indexOf('https://') === 0) {
          img.src = val;
          box.style.display = 'flex';
          status.textContent = 'Anteprima URL esterno';
        } else {
          box.style.display = 'none';
        }
      }

      if (input) {
        input.addEventListener('input', updatePreview);
        updatePreview();
      }
      if (stockInput && dispSelect) {
        stockInput.addEventListener('input', function () {
          if (String(stockInput.value).trim() === '0') {
            dispSelect.value = 'Non disponibile';
          }
        });
      }
    })();
  </script>

</section>

<section class="form-section" aria-labelledby="inventory-details-title">
  <div class="form-section-heading">
    <h2 id="inventory-details-title">Gestione interna</h2>
    <p>Stock e note sono riservati all'amministrazione.</p>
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
</section>
