package tn.unishop.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.service.CommandeService;
import tn.unishop.service.ErreurCommande;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/commandes")
public class CommandesApiServlet extends JsonServlet {
    private final CommandeService commandes = new CommandeService();

    public record DemandeCommande(String nom, String email, Integer produitId, Integer quantite) { }

    @Override protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String type = request.getContentType();
        if (type == null || !type.split(";", 2)[0].trim().equalsIgnoreCase("application/json")) {
            erreur(response, 415, "Le contenu doit être au format JSON."); return;
        }
        try {
            DemandeCommande demande = JSON.readValue(request.getInputStream(), DemandeCommande.class);
            if (demande == null || demande.produitId() == null || demande.quantite() == null) {
                erreur(response, 400, "Produit et quantité requis."); return;
            }
            int id = commandes.enregistrer(demande.nom(), demande.email(), demande.produitId(), demande.quantite());
            envoyer(response, 201, Map.of("commandeId", id));
        } catch (JsonProcessingException e) {
            erreur(response, 400, "JSON invalide.");
        } catch (ErreurCommande e) { erreurMetier(response, e); }
          catch (SQLException e) { erreurBase(response, e); }
    }
}
