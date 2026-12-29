package it.shoppingrao.carrello.exception;

import it.shoppingrao.carrello.xml.XmlSerializerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Gestore centralizzato delle eccezioni REST del Servizio 1.
 * Restituisce sempre una risposta XML strutturata (<errore><codice>...</codice><messaggio>...</messaggio></errore>)
 * con il relativo codice di stato HTTP (400, 404, 503, 500).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final XmlSerializerService xmlSerializerService;

    public GlobalExceptionHandler(XmlSerializerService xmlSerializerService) {
        this.xmlSerializerService = xmlSerializerService;
    }

    @ExceptionHandler(RichiestaNonValidaException.class)
    public ResponseEntity<String> handleBadRequest(RichiestaNonValidaException ex) {
        return buildXmlError(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage());
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<String> handleParamErrors(Exception ex) {
        return buildXmlError(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                "Parametri della richiesta non validi o mancanti.");
    }

    @ExceptionHandler(RisorsaNonTrovataException.class)
    public ResponseEntity<String> handleNotFound(RisorsaNonTrovataException ex) {
        return buildXmlError(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(ServizioEsternoException.class)
    public ResponseEntity<String> handleExternalService(ServizioEsternoException ex) {
        log.warn("Errore comunicazione verso Servizio 2 (archivio prodotti): {}", ex.getMessage());
        return buildXmlError(HttpStatus.SERVICE_UNAVAILABLE, "ARCHIVIO_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGeneric(Exception ex) {
        log.error("Errore interno non gestito", ex);
        return buildXmlError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Errore interno durante l'elaborazione della richiesta.");
    }

    private ResponseEntity<String> buildXmlError(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_XML)
                .body(xmlSerializerService.serializeErrore(code, message));
    }
}
