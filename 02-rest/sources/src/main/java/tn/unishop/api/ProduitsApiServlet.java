package tn.unishop.api;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.service.ProduitService;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/produits/*")
public class ProduitsApiServlet extends JsonServlet {
    private final ProduitService produits = new ProduitService();

    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String chemin = request.getPathInfo();
        try {
            if (chemin == null || chemin.equals("/")) {
                envoyer(response, 200, produits.catalogue(request.getParameter("q")));
                return;
            }
            if (!chemin.matches("/[0-9]+")) {
                erreur(response, 404, "Ressource introuvable."); return;
            }
            int id = Integer.parseInt(chemin.substring(1));
            var produit = produits.trouverParId(id);
            if (produit.isEmpty()) { erreur(response, 404, "Produit introuvable."); return; }
            envoyer(response, 200, produit.get());
        } catch (IllegalArgumentException e) {
            erreur(response, 400, "Identifiant produit invalide.");
        } catch (SQLException e) { erreurBase(response, e); }
    }
}
