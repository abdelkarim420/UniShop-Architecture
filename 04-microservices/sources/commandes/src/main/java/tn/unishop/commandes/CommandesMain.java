package tn.unishop.commandes;

import tn.unishop.commun.Base;
import tn.unishop.commun.Http;
import tn.unishop.commun.Contrats.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;
import java.util.UUID;
import static tn.unishop.commun.Http.*;

public final class CommandesMain {
    private final Base base;
    private final String catalogue = adresse("UNISHOP_CATALOGUE_URL", "http://127.0.0.1:8092");
    private final String stock = adresse("UNISHOP_STOCK_URL", "http://127.0.0.1:8093");
    CommandesMain() throws Exception {
        base = new Base("commandes");
        try (var c = base.ouvrir(); var s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS commande(id VARCHAR(36) PRIMARY KEY, nom VARCHAR(120) NOT NULL, email VARCHAR(180) NOT NULL, produit_id INT NOT NULL, quantite INT NOT NULL, prix DECIMAL(10,2) NOT NULL, statut VARCHAR(30) NOT NULL)");
        }
    }
    private static String uuid(String id) {
        try { if (UUID.fromString(id).toString().equalsIgnoreCase(id)) return id.toLowerCase(Locale.ROOT); }
        catch (IllegalArgumentException | NullPointerException ignored) { }
        throw new Erreur(400, "Identifiant de commande invalide, UUID requis");
    }
    private Commande trouver(String id) throws SQLException {
        try (var c = base.ouvrir(); var p = c.prepareStatement("SELECT * FROM commande WHERE id=?")) {
            p.setString(1, id);
            try (var r = p.executeQuery()) {
                if (!r.next()) return null;
                int quantite = r.getInt("quantite");
                BigDecimal prix = r.getBigDecimal("prix");
                return new Commande(id, r.getString("nom"), r.getString("email"), r.getInt("produit_id"), quantite,
                    prix, prix.multiply(BigDecimal.valueOf(quantite)), r.getString("statut"));
            }
        }
    }
    private void statut(String id, String statut) throws SQLException {
        try (var c = base.ouvrir(); var p = c.prepareStatement("UPDATE commande SET statut=? WHERE id=?")) {
            p.setString(1, statut); p.setString(2, id); p.executeUpdate();
        }
    }
    private void enregistrer(DemandeCommande d, String id, Produit produit) throws SQLException {
        try (var c = base.ouvrir(); var p = c.prepareStatement("INSERT INTO commande VALUES (?,?,?,?,?,?,'EN_ATTENTE')")) {
            p.setString(1, id); p.setString(2, d.nom().trim()); p.setString(3, d.email().trim());
            p.setInt(4, d.produitId()); p.setInt(5, d.quantite()); p.setBigDecimal(6, produit.prix()); p.executeUpdate();
        }
    }
    private Erreur indisponible() { return new Erreur(503, "Service indisponible. Réessayer avec le même identifiant de commande"); }
    private synchronized Http.Reponse creer(DemandeCommande d) throws Exception {
        if (d == null || d.nom() == null || d.nom().isBlank() || d.nom().trim().length() > 120 || d.email() == null
            || d.email().trim().length() > 180 || !d.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
            || d.produitId() == null || d.produitId() < 1 || d.quantite() == null || d.quantite() < 1)
            throw new Erreur(400, "Nom, e-mail, produit et quantité valides requis");
        String id = uuid(d.id());
        Commande existante = trouver(id);
        boolean nouvelle = existante == null;
        if (existante != null) {
            if (!existante.nom().equals(d.nom().trim()) || !existante.email().equals(d.email().trim())
                || existante.produitId() != d.produitId() || existante.quantite() != d.quantite())
                throw new Erreur(409, "Identifiant déjà utilisé pour une autre demande");
            if (existante.statut().equals("CONFIRMEE")) return ok(existante);
            if (!existante.statut().equals("EN_ATTENTE")) throw new Erreur(409, "Commande refusée ou annulée");
        } else {
            Produit produit;
            try { produit = appeler("GET", catalogue + "/produits/" + d.produitId(), null, Produit.class); }
            catch (Erreur e) { if (e.code == 404) throw new Erreur(404, "Produit introuvable"); throw indisponible(); }
            catch (IOException e) { throw indisponible(); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw indisponible(); }
            enregistrer(d, id, produit);
        }
        try {
            appeler("POST", stock + "/reservations", new DemandeReservation(id, d.produitId(), d.quantite()), Reservation.class);
        } catch (Erreur e) {
            if (e.code == 404 || e.code == 409) { statut(id, "REFUSEE"); throw new Erreur(409, "Stock indisponible"); }
            throw indisponible();
        } catch (IOException e) { throw indisponible(); }
          catch (InterruptedException e) { Thread.currentThread().interrupt(); throw indisponible(); }
        statut(id, "CONFIRMEE");
        return new Http.Reponse(nouvelle ? 201 : 200, trouver(id));
    }
    private synchronized Commande annuler(String identifiant) throws Exception {
        String id = uuid(identifiant);
        Commande commande = trouver(id);
        if (commande == null) throw new Erreur(404, "Commande introuvable");
        if (commande.statut().equals("ANNULEE")) return commande;
        if (!commande.statut().equals("CONFIRMEE") && !commande.statut().equals("ANNULATION_EN_COURS"))
            throw new Erreur(409, "Commande non annulable");
        statut(id, "ANNULATION_EN_COURS");
        try { appeler("POST", stock + "/reservations/" + id + "/annuler", java.util.Map.of(), Reservation.class); }
        catch (Erreur | IOException e) { throw indisponible(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw indisponible(); }
        statut(id, "ANNULEE");
        return trouver(id);
    }
    private Http.Reponse traiter(com.sun.net.httpserver.HttpExchange e) throws Exception {
        String chemin = e.getRequestURI().getPath(), methode = e.getRequestMethod();
        if (methode.equals("POST") && chemin.equals("/commandes")) return creer(lire(e, DemandeCommande.class));
        if (chemin.startsWith("/commandes/")) {
            String suite = chemin.substring("/commandes/".length());
            if (methode.equals("POST") && suite.endsWith("/annuler")) return ok(annuler(suite.substring(0, suite.length() - 8)));
            if (methode.equals("GET")) {
                Commande commande = trouver(uuid(suite));
                if (commande == null) throw new Erreur(404, "Commande introuvable");
                return ok(commande);
            }
        }
        throw new Erreur(404, "Ressource introuvable");
    }
    public static void main(String[] args) throws Exception {
        var commandes = new CommandesMain();
        lancer(port("UNISHOP_COMMANDES_PORT", 8094), commandes::traiter);
    }
}
