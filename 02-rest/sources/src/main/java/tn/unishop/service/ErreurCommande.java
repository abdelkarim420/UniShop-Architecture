package tn.unishop.service;

/** Erreur métier dont le type permet aux interfaces de choisir leur réponse. */
public class ErreurCommande extends IllegalArgumentException {
    public enum Type { DONNEES_INVALIDES, PRODUIT_INTROUVABLE, STOCK_INSUFFISANT }
    private final Type type;
    public ErreurCommande(Type type, String message) { super(message); this.type = type; }
    public Type getType() { return type; }
}
