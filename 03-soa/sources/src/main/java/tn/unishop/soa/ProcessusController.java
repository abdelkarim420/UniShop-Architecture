package tn.unishop.soa;

import java.util.HashMap;
import java.util.Map;
import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestController
public class ProcessusController {
    private final RuntimeService runtime;
    private final HistoryService history;
    public record Demande(String nom, String email, Integer produitId, Integer quantite) { }

    public ProcessusController(RuntimeService runtime, HistoryService history) {
        this.runtime = runtime;
        this.history = history;
    }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("etat", "pret"); }

    @PostMapping("/processus/commandes")
    public ResponseEntity<Map<String, Object>> commander(@RequestBody(required = false) Demande d) {
        if (d == null || d.nom() == null || d.nom().isBlank() || d.email() == null || !d.email().contains("@")
            || d.produitId() == null || d.produitId() < 1 || d.quantite() == null || d.quantite() < 1)
            return ResponseEntity.badRequest().body(Map.of("statut", "DEMANDE_INVALIDE"));
        try {
            var variables = new HashMap<String, Object>();
            variables.put("nom", d.nom());
            variables.put("email", d.email());
            variables.put("produitId", d.produitId());
            variables.put("quantite", d.quantite());
            var instance = runtime.startProcessInstanceByKey("commandeUniShop", variables);
            var valeurs = new HashMap<String, Object>();
            history.createHistoricVariableInstanceQuery().processInstanceId(instance.getId()).list()
                .forEach(v -> valeurs.put(v.getVariableName(), v.getValue()));
            String statut = (String) valeurs.get("statut");
            var resultat = new HashMap<String, Object>();
            resultat.put("statut", statut);
            resultat.put("instanceId", instance.getId());
            if (valeurs.containsKey("commandeId")) resultat.put("commandeId", valeurs.get("commandeId"));
            HttpStatus code = switch (statut) {
                case "COMMANDEE" -> HttpStatus.CREATED;
                case "PRODUIT_INTROUVABLE" -> HttpStatus.NOT_FOUND;
                default -> HttpStatus.CONFLICT;
            };
            return ResponseEntity.status(code).body(resultat);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("statut", "SERVICE_INDISPONIBLE",
                "message", "Vérifier le résultat avant de relancer une commande."));
        }
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalide() {
        return ResponseEntity.badRequest().body(Map.of("statut", "JSON_INVALIDE"));
    }
}
