package com.travelmate.destination_service.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) {
        return corps(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return corps(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> requeteInvalide(Exception e) {
        return corps(HttpStatus.BAD_REQUEST, "Requête invalide : vérifiez les données envoyées.");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Map<String, Object>> doublon(DuplicateKeyException e) {
        return corps(HttpStatus.CONFLICT, "Cette ressource existe déjà.");
    }

    private ResponseEntity<Map<String, Object>> corps(HttpStatus status, String message) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("status", status.value());
        corps.put("error", status.name());
        corps.put("message", message);
        corps.put("timestamp", java.time.LocalDateTime.now().toString());
        return ResponseEntity.status(status).body(corps);
    }

    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, Object>> serviceIndisponible(RetryableException e) {
        return corps(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible, réessayez plus tard.");
    }

    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> reponseIllisible(DecodeException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Réponse du service distant illisible.");
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> erreurDistante(FeignException e) {
        return corps(HttpStatus.BAD_GATEWAY, "Erreur du service distant.");
    }
}
