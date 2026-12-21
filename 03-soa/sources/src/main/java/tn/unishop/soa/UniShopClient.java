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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UniShopClient {
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String base;
    public UniShopClient(ObjectMapper json, @Value("${unishop.api.base}") String base) {
        this.json = json;
        this.base = base.replaceAll("/+$", "");
    }
    public Optional<Integer> stock(int id) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(base + "/produits/" + id)).timeout(Duration.ofSeconds(10)).GET().build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) return Optional.empty();
        if (response.statusCode() != 200) throw new IOException("Consultation produit : HTTP " + response.statusCode());
        JsonNode produit = json.readTree(response.body());
        if (produit == null || !produit.path("stock").isIntegralNumber()) throw new IOException("Stock absent de la réponse");
        return Optional.of(produit.get("stock").intValue());
    }
    public Optional<Long> commander(String nom, String email, int produitId, int quantite) throws IOException, InterruptedException {
        String body = json.writeValueAsString(Map.of("nom", nom, "email", email, "produitId", produitId, "quantite", quantite));
        var request = HttpRequest.newBuilder(URI.create(base + "/commandes")).timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404 || response.statusCode() == 409) return Optional.empty();
        if (response.statusCode() != 201) throw new IOException("Création commande : HTTP " + response.statusCode());
        JsonNode id = json.readTree(response.body());
        if (id == null || !id.path("commandeId").isIntegralNumber()) throw new IOException("Identifiant de commande absent de la réponse");
        return Optional.of(id.get("commandeId").longValue());
    }
}
