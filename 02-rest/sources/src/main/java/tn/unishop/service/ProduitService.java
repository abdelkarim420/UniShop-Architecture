package tn.unishop.service;

import tn.unishop.dao.ProduitDAO;
import tn.unishop.model.Produit;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Point d'entrée métier partagé par les interfaces JSP et REST. */
public class ProduitService {
    private final ProduitDAO produits;

    public ProduitService() { this(new ProduitDAO()); }
    public ProduitService(ProduitDAO produits) { this.produits = produits; }

    public List<Produit> catalogue(String terme) throws SQLException {
        return terme == null || terme.isBlank() ? produits.lister() : produits.rechercher(terme.trim());
    }

    public Optional<Produit> trouverParId(int id) throws SQLException {
        if (id < 1) throw new IllegalArgumentException("Identifiant produit invalide.");
        return produits.trouverParId(id);
    }

    public List<Produit> lister() throws SQLException { return catalogue(null); }
    public List<Produit> rechercher(String terme) throws SQLException { return catalogue(terme); }
}
