package tn.unishop.soa;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

@Component
public class ConsulterProduit implements JavaDelegate {
    private final UniShopClient client;
    public ConsulterProduit(UniShopClient client) { this.client = client; }

    @Override public void execute(DelegateExecution execution) {
        try {
            int id = ((Number) execution.getVariable("produitId")).intValue();
            int quantite = ((Number) execution.getVariable("quantite")).intValue();
            var stock = client.stock(id);
            execution.setVariable("produitTrouve", stock.isPresent());
            execution.setVariable("stockSuffisant", stock.orElse(0) >= quantite);
            execution.setVariable("statut", stock.isEmpty() ? "PRODUIT_INTROUVABLE" : stock.get() < quantite ? "STOCK_INSUFFISANT" : "PRET");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Consultation interrompue", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Service produit indisponible", e);
        }
    }
}
