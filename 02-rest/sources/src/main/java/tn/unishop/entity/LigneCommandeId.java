package tn.unishop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class LigneCommandeId implements Serializable {
    @Column(name = "commande_id", nullable = false)
    private Integer commandeId;

    @Column(name = "produit_id", nullable = false)
    private Integer produitId;

    public LigneCommandeId() { }

    public LigneCommandeId(Integer commandeId, Integer produitId) {
        this.commandeId = commandeId;
        this.produitId = produitId;
    }

    public Integer getCommandeId() { return commandeId; }
    public void setCommandeId(Integer commandeId) { this.commandeId = commandeId; }
    public Integer getProduitId() { return produitId; }
    public void setProduitId(Integer produitId) { this.produitId = produitId; }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LigneCommandeId other)) return false;
        return Objects.equals(commandeId, other.commandeId) && Objects.equals(produitId, other.produitId);
    }

    @Override public int hashCode() { return Objects.hash(commandeId, produitId); }
}
