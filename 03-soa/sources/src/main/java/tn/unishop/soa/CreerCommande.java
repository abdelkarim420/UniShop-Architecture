package tn.unishop.soa;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Component
public class CreerCommande implements JavaDelegate {
    private final UniShopClient client;
    public CreerCommande(UniShopClient client) { this.client = client; }

    @Override public void execute(DelegateExecution execution) {
        try {
            var id = client.commander((String) execution.getVariable("nom"), (String) execution.getVariable("email"),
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
