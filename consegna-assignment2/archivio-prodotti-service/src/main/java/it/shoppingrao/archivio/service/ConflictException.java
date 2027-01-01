package it.shoppingrao.archivio.service;

/**
 * Sollevata in caso di conflitto di modifica concorrente (optimistic locking su data_aggiornamento).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
