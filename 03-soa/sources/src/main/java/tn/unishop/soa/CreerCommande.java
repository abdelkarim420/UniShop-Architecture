package tn.unishop.soa;

import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;

public class CreerCommande implements JavaDelegate {
    @Override public void execute(DelegateExecution execution) {
        try {
            var id = new UniShopClient().commander((String) execution.getVariable("nom"), (String) execution.getVariable("email"),
                ((Number) execution.getVariable("produitId")).intValue(), ((Number) execution.getVariable("quantite")).intValue());
            execution.setVariable("commandeAcceptee", id.isPresent());
            execution.setVariable("statut", id.isPresent() ? "COMMANDEE" : "COMMANDE_REFUSEE");
            id.ifPresent(value -> execution.setVariable("commandeId", value));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Commande interrompue, résultat à vérifier", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Service commande indisponible, résultat à vérifier", e);
        }
    }
}
