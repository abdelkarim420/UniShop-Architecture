package tn.unishop.service;

import tn.unishop.dao.CommandeDAO;
import java.sql.SQLException;
import static tn.unishop.service.ErreurCommande.Type.DONNEES_INVALIDES;

public class CommandeService {
    private final CommandeDAO commandes;
    public CommandeService() { this(new CommandeDAO()); }
    public CommandeService(CommandeDAO commandes) { this.commandes = commandes; }

    public int enregistrer(String nom, String email, int produitId, int quantite) throws SQLException {
        if (nom == null || nom.isBlank() || nom.trim().length() > 120 || email == null
                || email.trim().length() > 180 || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || produitId < 1 || quantite < 1) {
            throw new ErreurCommande(DONNEES_INVALIDES, "Nom, e-mail, produit ou quantité invalide.");
        }
        return commandes.enregistrer(nom.trim(), email.trim(), produitId, quantite);
    }
}
