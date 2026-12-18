package tn.unishop.soa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

public final class UniShopClient {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final String base = System.getenv().getOrDefault("UNISHOP_API_BASE", "http://localhost:8080/UniShop-rest/api").replaceAll("/+$", "");

    public Optional<Integer> stock(int id) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(base + "/produits/" + id)).timeout(Duration.ofSeconds(10)).GET().build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) return Optional.empty();
        if (response.statusCode() != 200) throw new IOException("Consultation produit : HTTP " + response.statusCode());
        JsonNode produit = JSON.readTree(response.body());
        if (!produit.path("stock").isIntegralNumber()) throw new IOException("Stock absent de la réponse");
        return Optional.of(produit.get("stock").intValue());
    }

    public Optional<Long> commander(String nom, String email, int produitId, int quantite) throws IOException, InterruptedException {
        String body = JSON.writeValueAsString(Map.of("nom", nom, "email", email, "produitId", produitId, "quantite", quantite));
        var request = HttpRequest.newBuilder(URI.create(base + "/commandes")).timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404 || response.statusCode() == 409) return Optional.empty();
        if (response.statusCode() != 201) throw new IOException("Création commande : HTTP " + response.statusCode());
        JsonNode id = JSON.readTree(response.body()).path("commandeId");
        if (!id.isIntegralNumber()) throw new IOException("Identifiant de commande absent de la réponse");
        return Optional.of(id.longValue());
    }
}
