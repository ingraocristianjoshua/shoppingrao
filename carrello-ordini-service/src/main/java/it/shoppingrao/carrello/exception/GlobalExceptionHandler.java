package it.shoppingrao.carrello.exception;

import it.shoppingrao.carrello.xml.XmlSerializerService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

/**
 * Gestore centralizzato delle eccezioni REST del Servizio 1.
 * Restituisce XML (<errore>) per gli endpoint carrello/ordini e JSON per auth/profilo/admin.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final XmlSerializerService xmlSerializerService;

    public GlobalExceptionHandler(XmlSerializerService xmlSerializerService) {
        this.xmlSerializerService = xmlSerializerService;
    }

    @ExceptionHandler(RichiestaNonValidaException.class)
    public ResponseEntity<?> handleBadRequest(RichiestaNonValidaException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage());
    }

    @ExceptionHandler(ConflittoRisorsaException.class)
    public ResponseEntity<?> handleConflict(ConflittoRisorsaException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.CONFLICT, "CONFLICT", ex.getMessage());
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<?> handleParamErrors(Exception ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                "Parametri o corpo della richiesta non validi o mancanti.");
    }

    @ExceptionHandler(RisorsaNonTrovataException.class)
    public ResponseEntity<?> handleNotFound(RisorsaNonTrovataException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.FORBIDDEN, "FORBIDDEN", ex.getMessage());
    }

    @ExceptionHandler(ServizioEsternoException.class)
    public ResponseEntity<?> handleExternalService(ServizioEsternoException ex, HttpServletRequest request) {
        log.warn("Errore comunicazione verso Servizio 2 (archivio prodotti): {}", ex.getMessage());
        return buildError(request, HttpStatus.SERVICE_UNAVAILABLE, "ARCHIVIO_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<?> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.NOT_FOUND, "NOT_FOUND", "Risorsa non trovata.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<?> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return buildError(request, HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", "Metodo HTTP non supportato.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Errore interno non gestito", ex);
        return buildError(request, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Errore interno durante l'elaborazione della richiesta.");
    }

    private ResponseEntity<?> buildError(HttpServletRequest request, HttpStatus status, String code, String message) {
        String uri = request != null ? request.getRequestURI() : "";
        if (uri.startsWith("/api/carrello") || uri.startsWith("/api/ordini")) {
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_XML)
                    .body(xmlSerializerService.serializeErrore(code, message));
        }
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("codice", code, "messaggio", message != null ? message : ""));
    }
}
