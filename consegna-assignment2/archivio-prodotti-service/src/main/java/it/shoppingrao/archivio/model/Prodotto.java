package it.shoppingrao.archivio.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Modello di dominio Prodotto (MVC Model).
 * Contiene sia i campi esportati nelle risposte XML che attributi interni aggiuntivi.
 */
public class Prodotto {

    private Long id;
    private String categoria;
    private String nome;
    private String descrizione;
    private BigDecimal prezzo;
    private String marca;
    private String immagine;
    private String disponibilita;

    // Campi aggiuntivi non esportati negli XML pubblici
    private String sku;
    private Integer quantitaStock;
    private boolean attivo = true;
    private String noteInterne;
    private LocalDateTime dataCreazione;
    private LocalDateTime dataAggiornamento;

    public Prodotto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public BigDecimal getPrezzo() {
        return prezzo;
    }

    public void setPrezzo(BigDecimal prezzo) {
        this.prezzo = prezzo;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getImmagine() {
        return immagine;
    }

    public void setImmagine(String immagine) {
        this.immagine = immagine;
    }

    public String getDisponibilita() {
        return disponibilita;
    }

    public void setDisponibilita(String disponibilita) {
        this.disponibilita = disponibilita;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getQuantitaStock() {
        return quantitaStock;
    }

    public void setQuantitaStock(Integer quantitaStock) {
        this.quantitaStock = quantitaStock;
    }

    public boolean isAttivo() {
        return attivo;
    }

    public void setAttivo(boolean attivo) {
        this.attivo = attivo;
    }

    public String getNoteInterne() {
        return noteInterne;
    }

    public void setNoteInterne(String noteInterne) {
        this.noteInterne = noteInterne;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public void setDataCreazione(LocalDateTime dataCreazione) {
        this.dataCreazione = dataCreazione;
    }

    public LocalDateTime getDataAggiornamento() {
        return dataAggiornamento;
    }

    public void setDataAggiornamento(LocalDateTime dataAggiornamento) {
        this.dataAggiornamento = dataAggiornamento;
    }
}
