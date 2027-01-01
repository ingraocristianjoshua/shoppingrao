package it.shoppingrao.carrello.exception;

public class ServizioEsternoException extends RuntimeException {
    public ServizioEsternoException(String message) {
        super(message);
    }

    public ServizioEsternoException(String message, Throwable cause) {
        super(message, cause);
    }
}
