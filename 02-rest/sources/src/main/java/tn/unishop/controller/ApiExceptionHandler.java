package tn.unishop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.unishop.service.ErreurCommande;

import java.util.Map;

/** Traduit les exceptions métier et HTTP en réponses JSON, à la place des catch des servlets. */
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ErreurCommande.class)
    public ResponseEntity<Map<String, String>> erreurMetier(ErreurCommande e) {
        HttpStatus statut = switch (e.getType()) {
            case DONNEES_INVALIDES -> HttpStatus.BAD_REQUEST;
            case PRODUIT_INTROUVABLE -> HttpStatus.NOT_FOUND;
            case STOCK_INSUFFISANT -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(statut).body(Map.of("erreur", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> demandeInvalide(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> jsonInvalide() {
        return ResponseEntity.badRequest().body(Map.of("erreur", "JSON invalide."));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, String>> typeNonSupporte() {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .body(Map.of("erreur", "Le contenu doit être au format JSON."));
    }
}
