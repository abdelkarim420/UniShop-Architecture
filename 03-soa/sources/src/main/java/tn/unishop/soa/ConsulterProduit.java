package tn.unishop.soa;

import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;

public class ConsulterProduit implements JavaDelegate {
    @Override public void execute(DelegateExecution execution) {
        try {
            int id = ((Number) execution.getVariable("produitId")).intValue();
            int quantite = ((Number) execution.getVariable("quantite")).intValue();
            var stock = new UniShopClient().stock(id);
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
