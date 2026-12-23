package tn.unishop.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.unishop.service.CommandeService;

import java.util.Map;

/** Remplace CommandesApiServlet : @RequestBody désérialise le JSON automatiquement. */
@RestController
@RequestMapping("/api/commandes")
public class CommandeController {
    private final CommandeService service;

    public record DemandeCommande(String nom, String email, Integer produitId, Integer quantite) { }

    public CommandeController(CommandeService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Map<String, ?>> commander(@RequestBody DemandeCommande demande) {
        if (demande == null || demande.produitId() == null || demande.quantite() == null) {
            return ResponseEntity.badRequest().body(Map.of("erreur", "Produit et quantité requis."));
        }
        int id = service.enregistrer(demande.nom(), demande.email(),
                                     demande.produitId(), demande.quantite());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("commandeId", id));
    }
}
