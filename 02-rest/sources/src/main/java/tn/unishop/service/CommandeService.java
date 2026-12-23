package tn.unishop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.entity.*;
import tn.unishop.repository.*;

import java.math.BigDecimal;
import static tn.unishop.service.ErreurCommande.Type.*;

/** Transaction de commande : vérification du stock, enregistrement client/commande/ligne et décrément. */
@Service
public class CommandeService {
    private final ProduitRepository produits;
    private final ClientRepository clients;
    private final CommandeRepository commandes;
    private final LigneCommandeRepository lignes;

    public CommandeService(ProduitRepository produits, ClientRepository clients,
                           CommandeRepository commandes, LigneCommandeRepository lignes) {
        this.produits = produits;
        this.clients = clients;
        this.commandes = commandes;
        this.lignes = lignes;
    }

    @Transactional
    public int enregistrer(String nom, String email, int produitId, int quantite) {
        if (nom == null || nom.isBlank() || nom.trim().length() > 120 || email == null
                || email.trim().length() > 180 || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || produitId < 1 || quantite < 1) {
            throw new ErreurCommande(DONNEES_INVALIDES, "Nom, e-mail, produit ou quantité invalide.");
        }
        Produit produit = produits.trouverPourMiseAJour(produitId)
            .orElseThrow(() -> new ErreurCommande(PRODUIT_INTROUVABLE, "Produit introuvable."));
        if (produit.getStock() < quantite) {
            throw new ErreurCommande(STOCK_INSUFFISANT, "Stock insuffisant pour la quantité demandée.");
        }
        Client client = clients.save(new Client(nom.trim(), email.trim()));
        BigDecimal total = produit.getPrix().multiply(BigDecimal.valueOf(quantite));
        Commande commande = commandes.save(new Commande(client, total));
        lignes.save(new LigneCommande(new LigneCommandeId(commande.getId(), produitId),
                                      quantite, produit.getPrix()));
        produit.setStock(produit.getStock() - quantite); // mise à jour par dirty checking JPA
        return commande.getId();
    }
}
