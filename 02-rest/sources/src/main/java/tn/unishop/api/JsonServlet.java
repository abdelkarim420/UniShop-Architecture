package tn.unishop.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.service.ErreurCommande;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

abstract class JsonServlet extends HttpServlet {
    protected static final ObjectMapper JSON = new ObjectMapper();

    protected void envoyer(HttpServletResponse response, int statut, Object contenu) throws IOException {
        response.setStatus(statut);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        JSON.writeValue(response.getWriter(), contenu);
    }

    protected void erreur(HttpServletResponse response, int statut, String message) throws IOException {
        envoyer(response, statut, Map.of("erreur", message));
    }

    protected void erreurMetier(HttpServletResponse response, ErreurCommande e) throws IOException {
        int statut = switch (e.getType()) {
            case DONNEES_INVALIDES -> 400;
            case PRODUIT_INTROUVABLE -> 404;
            case STOCK_INSUFFISANT -> 409;
        };
        erreur(response, statut, e.getMessage());
    }

    protected void erreurBase(HttpServletResponse response, SQLException e) throws IOException {
        getServletContext().log("Erreur d'accès aux données UniShop", e);
        erreur(response, 500, "Erreur d'accès aux données.");
    }
}
