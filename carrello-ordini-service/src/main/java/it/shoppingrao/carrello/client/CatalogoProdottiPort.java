package it.shoppingrao.carrello.client;

/**
 * Porta di astrazione verso il catalogo prodotti esterno (Dependency Inversion Principle).
 * Permette a CarrelloService di non dipendere direttamente da RestTemplate/HTTP.
 */
public interface CatalogoProdottiPort {

    ProdottoEsternoDto getProdottoById(long idProdotto);
}
