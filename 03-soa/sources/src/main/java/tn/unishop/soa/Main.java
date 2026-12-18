package tn.unishop.soa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.ProcessEngineConfiguration;

public final class Main {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ProcessEngine engine;
    public record Demande(String nom, String email, Integer produitId, Integer quantite) { }

    public static void main(String[] args) throws IOException {
        engine = ProcessEngineConfiguration.createStandaloneInMemProcessEngineConfiguration()
            .setJdbcUrl("jdbc:h2:mem:unishop_soa;DB_CLOSE_DELAY=-1")
            .setDatabaseSchemaUpdate(ProcessEngineConfiguration.DB_SCHEMA_UPDATE_TRUE)
            .setHistory("full").setAsyncExecutorActivate(false).buildProcessEngine();
        engine.getRepositoryService().createDeployment().addClasspathResource("processes/commande-unishop.bpmn20.xml").deploy();
        int port = Integer.parseInt(System.getenv().getOrDefault("UNISHOP_PORT", "8091"));
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        var executor = Executors.newFixedThreadPool(4);
        server.setExecutor(executor);
        server.createContext("/health", exchange -> envoyer(exchange, 200, Map.of("etat", "pret")));
        server.createContext("/processus/commandes", Main::traiter);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { server.stop(0); executor.shutdown(); engine.close(); }));
        server.start();
        System.out.println("Orchestration UniShop disponible sur http://127.0.0.1:" + port);
    }

    private static void traiter(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/processus/commandes")) {
            envoyer(exchange, 404, Map.of("statut", "INTROUVABLE")); return;
        }
        if (!exchange.getRequestMethod().equals("POST")) {
            exchange.getResponseHeaders().set("Allow", "POST");
            envoyer(exchange, 405, Map.of("statut", "METHODE_INVALIDE")); return;
        }
        Demande demande;
        try {
            byte[] body = exchange.getRequestBody().readNBytes(16385);
            if (body.length > 16384) { envoyer(exchange, 413, Map.of("statut", "REQUETE_TROP_GRANDE")); return; }
            demande = JSON.readValue(body, Demande.class);
        } catch (IOException e) { envoyer(exchange, 400, Map.of("statut", "JSON_INVALIDE")); return; }
        if (demande == null || demande.nom() == null || demande.nom().isBlank() || demande.email() == null
            || !demande.email().contains("@") || demande.produitId() == null || demande.produitId() < 1
            || demande.quantite() == null || demande.quantite() < 1) {
            envoyer(exchange, 400, Map.of("statut", "DEMANDE_INVALIDE")); return;
        }
        try {
            var variables = new HashMap<String, Object>();
            variables.put("nom", demande.nom());
            variables.put("email", demande.email());
            variables.put("produitId", demande.produitId());
            variables.put("quantite", demande.quantite());
            var instance = engine.getRuntimeService().startProcessInstanceByKey("commandeUniShop", variables);
            var historique = engine.getHistoryService().createHistoricVariableInstanceQuery().processInstanceId(instance.getId()).list();
            var valeurs = new HashMap<String, Object>();
            historique.forEach(v -> valeurs.put(v.getVariableName(), v.getValue()));
            String statut = (String) valeurs.get("statut");
            var resultat = new HashMap<String, Object>();
            resultat.put("statut", statut);
            resultat.put("instanceId", instance.getId());
            if (valeurs.containsKey("commandeId")) resultat.put("commandeId", valeurs.get("commandeId"));
            int code = switch (statut) {
                case "COMMANDEE" -> 201;
                case "PRODUIT_INTROUVABLE" -> 404;
                default -> 409;
            };
            envoyer(exchange, code, resultat);
        } catch (RuntimeException e) {
            System.err.println("Échec du processus : " + e.getClass().getSimpleName());
            envoyer(exchange, 502, Map.of("statut", "SERVICE_INDISPONIBLE", "message", "Vérifier le résultat avant de relancer une commande."));
        }
    }

    private static void envoyer(HttpExchange exchange, int code, Map<String, ?> contenu) throws IOException {
        byte[] body = JSON.writeValueAsBytes(contenu);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(code, body.length);
        try (var sortie = exchange.getResponseBody()) { sortie.write(body); }
    }
}
