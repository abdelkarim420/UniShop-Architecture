package tn.unishop.service;

import org.springframework.stereotype.Service;
import tn.unishop.entity.Produit;
import tn.unishop.repository.ProduitRepository;

import java.util.List;
import java.util.Optional;

/** Règles métier de consultation du catalogue, sans dépendance HTTP ni JDBC. */
@Service
public class ProduitService {
    private final ProduitRepository produits;

    public ProduitService(ProduitRepository produits) { this.produits = produits; }

    public List<Produit> catalogue(String terme) {
        return terme == null || terme.isBlank()
            ? produits.findAll(org.springframework.data.domain.Sort.by("nom"))
            : produits.rechercher(terme.trim());
    }

    public Optional<Produit> trouverParId(int id) {
        if (id < 1) throw new IllegalArgumentException("Identifiant produit invalide.");
        return produits.findById(id);
    }
}
