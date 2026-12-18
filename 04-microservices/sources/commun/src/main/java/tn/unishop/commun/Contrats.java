package tn.unishop.commun;

import java.math.BigDecimal;

public final class Contrats {
    private Contrats() { }
    public record Produit(int id, String nom, String description, BigDecimal prix, String categorie) { }
    public record Disponibilite(int produitId, int disponible) { }
    public record Reservation(String id, int produitId, int quantite, String statut) { }
    public record DemandeReservation(String id, Integer produitId, Integer quantite) { }
    public record DemandeCommande(String id, String nom, String email, Integer produitId, Integer quantite) { }
    public record Commande(String id, String nom, String email, int produitId, int quantite,
                           BigDecimal prixUnitaire, BigDecimal total, String statut) { }
}
