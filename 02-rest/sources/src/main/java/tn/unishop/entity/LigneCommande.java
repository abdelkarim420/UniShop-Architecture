package tn.unishop.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "LigneCommande")
public class LigneCommande {
    @EmbeddedId
    private LigneCommandeId id;

    @Column(nullable = false)
    private int quantite;

    @Column(name = "prix_unitaire", nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    public LigneCommande() { }

    public LigneCommande(LigneCommandeId id, int quantite, BigDecimal prixUnitaire) {
        this.id = id;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    public LigneCommandeId getId() { return id; }
    public void setId(LigneCommandeId id) { this.id = id; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }
}
