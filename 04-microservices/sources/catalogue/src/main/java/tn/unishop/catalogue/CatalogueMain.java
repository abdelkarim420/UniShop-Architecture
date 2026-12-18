package tn.unishop.catalogue;

import tn.unishop.commun.Base;
import tn.unishop.commun.Http;
import tn.unishop.commun.Contrats.Produit;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import static tn.unishop.commun.Http.*;

public final class CatalogueMain {
    private final Base base;
    CatalogueMain() throws Exception {
        base = new Base("catalogue");
        try (var c = base.ouvrir(); var s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS produit(id INT PRIMARY KEY, nom VARCHAR(120), description VARCHAR(1000), prix DECIMAL(10,2), categorie VARCHAR(80))");
            try (var r = s.executeQuery("SELECT COUNT(*) FROM produit")) {
                r.next();
                if (r.getInt(1) == 0) {
                    s.execute("INSERT INTO produit VALUES (1,'Ordinateur portable','Ordinateur portable pour les études et le développement.',1899.00,'Informatique'),(2,'Souris sans fil','Souris sans fil avec récepteur USB.',49.90,'Accessoires'),(3,'Clavier USB','Clavier USB AZERTY.',69.00,'Accessoires'),(4,'Casque audio','Casque audio filaire avec microphone.',119.50,'Audio')");
                }
            }
        }
    }
    private Produit produit(ResultSet r) throws SQLException {
        return new Produit(r.getInt("id"), r.getString("nom"), r.getString("description"), r.getBigDecimal("prix"), r.getString("categorie"));
    }
    private Http.Reponse traiter(com.sun.net.httpserver.HttpExchange e) throws Exception {
        String chemin = e.getRequestURI().getPath();
        if (!e.getRequestMethod().equals("GET")) throw new Erreur(405, "Méthode non autorisée");
        try (var c = base.ouvrir()) {
            if (chemin.equals("/produits")) {
                String q = parametre(e.getRequestURI(), "q");
                try (var p = c.prepareStatement("SELECT * FROM produit WHERE LOWER(nom) LIKE ? OR LOWER(categorie) LIKE ? ORDER BY id")) {
                    String terme = "%" + (q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT)) + "%";
                    p.setString(1, terme); p.setString(2, terme);
                    try (var r = p.executeQuery()) {
                        var liste = new ArrayList<Produit>();
                        while (r.next()) liste.add(produit(r));
                        return ok(liste);
                    }
                }
            }
            if (chemin.startsWith("/produits/")) {
                int id = identifiant(chemin.substring("/produits/".length()));
                try (var p = c.prepareStatement("SELECT * FROM produit WHERE id=?")) {
                    p.setInt(1, id);
                    try (var r = p.executeQuery()) { if (r.next()) return ok(produit(r)); }
                }
            }
        }
        throw new Erreur(404, "Produit introuvable");
    }
    public static void main(String[] args) throws Exception {
        var catalogue = new CatalogueMain();
        lancer(port("UNISHOP_CATALOGUE_PORT", 8092), catalogue::traiter);
    }
}
