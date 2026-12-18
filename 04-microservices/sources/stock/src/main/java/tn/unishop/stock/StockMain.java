package tn.unishop.stock;

import tn.unishop.commun.Base;
import tn.unishop.commun.Http;
import tn.unishop.commun.Contrats.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import static tn.unishop.commun.Http.*;

public final class StockMain {
    private final Base base;
    StockMain() throws Exception {
        base = new Base("stock");
        try (var c = base.ouvrir(); var s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS stock(produit_id INT PRIMARY KEY, disponible INT NOT NULL CHECK(disponible >= 0))");
            s.execute("CREATE TABLE IF NOT EXISTS reservation(id VARCHAR(36) PRIMARY KEY, produit_id INT NOT NULL, quantite INT NOT NULL, statut VARCHAR(20) NOT NULL)");
            s.execute("INSERT INTO stock SELECT 1,12 WHERE NOT EXISTS(SELECT 1 FROM stock WHERE produit_id=1)");
            s.execute("INSERT INTO stock SELECT 2,40 WHERE NOT EXISTS(SELECT 1 FROM stock WHERE produit_id=2)");
            s.execute("INSERT INTO stock SELECT 3,25 WHERE NOT EXISTS(SELECT 1 FROM stock WHERE produit_id=3)");
            s.execute("INSERT INTO stock SELECT 4,18 WHERE NOT EXISTS(SELECT 1 FROM stock WHERE produit_id=4)");
        }
    }
    private static String uuid(String id) {
        try { if (UUID.fromString(id).toString().equalsIgnoreCase(id)) return id.toLowerCase(java.util.Locale.ROOT); }
        catch (IllegalArgumentException | NullPointerException ignored) { }
        throw new Erreur(400, "Identifiant de réservation invalide");
    }
    private Reservation reservation(Connection c, String id) throws SQLException {
        try (var p = c.prepareStatement("SELECT * FROM reservation WHERE id=?")) {
            p.setString(1, id);
            try (var r = p.executeQuery()) {
                return r.next() ? new Reservation(id, r.getInt("produit_id"), r.getInt("quantite"), r.getString("statut")) : null;
            }
        }
    }
    private synchronized Reservation reserver(DemandeReservation d) throws SQLException {
        if (d == null || d.produitId() == null || d.produitId() < 1 || d.quantite() == null || d.quantite() < 1)
            throw new Erreur(400, "Produit et quantité requis");
        String id = uuid(d.id());
        try (var c = base.ouvrir()) {
            c.setAutoCommit(false);
            try {
                Reservation existante = reservation(c, id);
                if (existante != null) {
                    if (existante.produitId() != d.produitId() || existante.quantite() != d.quantite() || !existante.statut().equals("ACTIVE"))
                        throw new Erreur(409, "Réservation incompatible ou annulée");
                    c.commit(); return existante;
                }
                try (var p = c.prepareStatement("UPDATE stock SET disponible=disponible-? WHERE produit_id=? AND disponible>=?")) {
                    p.setInt(1, d.quantite()); p.setInt(2, d.produitId()); p.setInt(3, d.quantite());
                    if (p.executeUpdate() != 1) {
                        try (var q = c.prepareStatement("SELECT 1 FROM stock WHERE produit_id=?")) {
                            q.setInt(1, d.produitId());
                            try (var r = q.executeQuery()) { if (!r.next()) throw new Erreur(404, "Produit absent du stock"); }
                        }
                        throw new Erreur(409, "Stock insuffisant");
                    }
                }
                try (var p = c.prepareStatement("INSERT INTO reservation VALUES (?,?,?,'ACTIVE')")) {
                    p.setString(1, id); p.setInt(2, d.produitId()); p.setInt(3, d.quantite()); p.executeUpdate();
                }
                c.commit(); return new Reservation(id, d.produitId(), d.quantite(), "ACTIVE");
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private synchronized Reservation annuler(String identifiant) throws SQLException {
        String id = uuid(identifiant);
        try (var c = base.ouvrir()) {
            c.setAutoCommit(false);
            try {
                var r = reservation(c, id);
                if (r == null) throw new Erreur(404, "Réservation introuvable");
                if (r.statut().equals("ACTIVE")) {
                    try (var p = c.prepareStatement("UPDATE stock SET disponible=disponible+? WHERE produit_id=?")) {
                        p.setInt(1, r.quantite()); p.setInt(2, r.produitId()); p.executeUpdate();
                    }
                    try (var p = c.prepareStatement("UPDATE reservation SET statut='ANNULEE' WHERE id=?")) {
                        p.setString(1, id); p.executeUpdate();
                    }
                }
                c.commit(); return new Reservation(id, r.produitId(), r.quantite(), "ANNULEE");
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    private Http.Reponse traiter(com.sun.net.httpserver.HttpExchange e) throws Exception {
        String chemin = e.getRequestURI().getPath(), methode = e.getRequestMethod();
        if (methode.equals("GET") && chemin.startsWith("/stocks/")) {
            int id = identifiant(chemin.substring(8));
            try (var c = base.ouvrir(); var p = c.prepareStatement("SELECT disponible FROM stock WHERE produit_id=?")) {
                p.setInt(1, id);
                try (var r = p.executeQuery()) { if (r.next()) return ok(new Disponibilite(id, r.getInt(1))); }
            }
            throw new Erreur(404, "Stock introuvable");
        }
        if (methode.equals("POST") && chemin.equals("/reservations")) return new Http.Reponse(201, reserver(lire(e, DemandeReservation.class)));
        if (methode.equals("POST") && chemin.startsWith("/reservations/") && chemin.endsWith("/annuler"))
            return ok(annuler(chemin.substring("/reservations/".length(), chemin.length() - "/annuler".length())));
        throw new Erreur(404, "Ressource introuvable");
    }
    public static void main(String[] args) throws Exception {
        var stock = new StockMain();
        lancer(port("UNISHOP_STOCK_PORT", 8093), stock::traiter);
    }
}
