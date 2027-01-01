package it.shoppingrao.carrello.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Ordine confermato tramite checkout e persistito sul database relazionale.
 */
@Entity
@Table(name = "ordini")
public class Ordine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utente_id", nullable = false)
    private Utente utente;

    @Column(name = "data_ordine", nullable = false)
    private LocalDateTime dataOrdine = LocalDateTime.now();

    @Column(nullable = false, length = 40)
    private String stato = StatoOrdine.CONFERMATO.name();

    @Column(name = "totale_complessivo", nullable = false, precision = 10, scale = 2)
    private BigDecimal totaleComplessivo;

    @Column(length = 500)
    private String note;

    @OneToMany(mappedBy = "ordine", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<OrdineElemento> elementi = new ArrayList<>();

    public Ordine() {
    }

    public void aggiungiElemento(OrdineElemento elemento) {
        elementi.add(elemento);
        elemento.setOrdine(this);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Utente getUtente() {
        return utente;
    }

    public void setUtente(Utente utente) {
        this.utente = utente;
    }

    public LocalDateTime getDataOrdine() {
        return dataOrdine;
    }

    public void setDataOrdine(LocalDateTime dataOrdine) {
        this.dataOrdine = dataOrdine;
    }

    public String getStato() {
        return stato;
    }

    public void setStato(String stato) {
        this.stato = stato;
    }

    public BigDecimal getTotaleComplessivo() {
        return totaleComplessivo;
    }

    public void setTotaleComplessivo(BigDecimal totaleComplessivo) {
        this.totaleComplessivo = totaleComplessivo;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public List<OrdineElemento> getElementi() {
        return elementi;
    }

    public void setElementi(List<OrdineElemento> elementi) {
        this.elementi = elementi;
    }
}
