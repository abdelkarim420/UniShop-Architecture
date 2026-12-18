package tn.unishop.commun;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Executors;

public final class Http {
    public static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    public record Reponse(int code, Object corps) { }
    public static class Erreur extends RuntimeException {
        public final int code;
        public Erreur(int code, String message) { super(message); this.code = code; }
    }
    @FunctionalInterface public interface Route { Reponse traiter(HttpExchange e) throws Exception; }
    public static Reponse ok(Object corps) { return new Reponse(200, corps); }
    public static <T> T lire(HttpExchange e, Class<T> type) throws IOException {
        byte[] data = e.getRequestBody().readNBytes(16385);
        if (data.length > 16384) throw new Erreur(413, "Requête trop grande");
        try { return JSON.readValue(data, type); }
        catch (IOException ex) { throw new Erreur(400, "JSON invalide"); }
    }
    public static int identifiant(String texte) {
        try { int id = Integer.parseInt(texte); if (id > 0) return id; }
        catch (NumberFormatException ignored) { }
        throw new Erreur(400, "Identifiant invalide");
    }
    public static String parametre(URI uri, String cle) {
        if (uri.getRawQuery() == null) return null;
        for (String paire : uri.getRawQuery().split("&")) {
            String[] morceaux = paire.split("=", 2);
            if (URLDecoder.decode(morceaux[0], StandardCharsets.UTF_8).equals(cle))
                return morceaux.length == 2 ? URLDecoder.decode(morceaux[1], StandardCharsets.UTF_8) : "";
        }
        return null;
    }
    public static void lancer(int port, Route route) throws IOException {
        String host = System.getenv().getOrDefault("UNISHOP_HOST", "127.0.0.1");
        HttpServer serveur = HttpServer.create(new InetSocketAddress(host, port), 0);
        var executor = Executors.newFixedThreadPool(8);
        serveur.setExecutor(executor);
        serveur.createContext("/", e -> {
            Reponse r;
            try { r = e.getRequestURI().getPath().equals("/health") ? ok(Map.of("etat", "pret")) : route.traiter(e); }
            catch (Erreur ex) { r = new Reponse(ex.code, Map.of("erreur", ex.getMessage())); }
            catch (Exception ex) {
                System.err.println("Échec de traitement : " + ex.getClass().getSimpleName());
                r = new Reponse(500, Map.of("erreur", "Erreur interne"));
            }
            byte[] data = JSON.writeValueAsBytes(r.corps());
            e.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            e.sendResponseHeaders(r.code(), data.length);
            try (var sortie = e.getResponseBody()) { sortie.write(data); }
            finally { e.close(); }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { serveur.stop(0); executor.shutdown(); }));
        serveur.start();
        System.out.println("Service disponible sur http://" + host + ":" + port);
    }
    public static <T> T appeler(String methode, String url, Object corps, Class<T> type) throws IOException, InterruptedException {
        var b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8));
        if (corps == null) b.GET();
        else b.header("Content-Type", "application/json").method(methode, HttpRequest.BodyPublishers.ofByteArray(JSON.writeValueAsBytes(corps)));
        var r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
        if (r.statusCode() < 200 || r.statusCode() >= 300) throw new Erreur(r.statusCode(), "Service distant : HTTP " + r.statusCode());
        return JSON.readValue(r.body(), type);
    }
    public static String adresse(String variable, String defaut) {
        return System.getenv().getOrDefault(variable, defaut).replaceAll("/+$", "");
    }
    public static int port(String variable, int defaut) {
        return Integer.parseInt(System.getenv().getOrDefault(variable, Integer.toString(defaut)));
    }
}
