package tn.unishop.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.unishop.entity.Produit;
import tn.unishop.service.ProduitService;

import java.util.List;

/** Remplace ProduitsApiServlet : les annotations décrivent la ressource REST. */
@RestController
@RequestMapping("/api/produits")
public class ProduitController {
    private final ProduitService service;

    public ProduitController(ProduitService service) { this.service = service; }

    @GetMapping
    public List<Produit> catalogue(@RequestParam(required = false) String q) {
        return service.catalogue(q);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Produit> produit(@PathVariable int id) {
        return ResponseEntity.of(service.trouverParId(id));
    }
}
