package tn.unishop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vérifie les contrats HTTP de l'API REST sur la base H2 isolée. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private static final String COMMANDER = """
        {"nom":"Test","email":"test@example.com","produitId":1,"quantite":2}
        """;

    @BeforeEach void reinitialiser() {
        jdbc.execute("DELETE FROM lignecommande");
        jdbc.execute("DELETE FROM commande");
        jdbc.execute("DELETE FROM client");
        jdbc.execute("UPDATE produit SET stock = 5 WHERE id = 1");
        jdbc.execute("DELETE FROM produit WHERE id <> 1");
    }

    @Test void catalogueEtRecherche() throws Exception {
        mvc.perform(get("/api/produits"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].stock").value(5));
        mvc.perform(get("/api/produits").param("q", "Souris"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test void detailProduit() throws Exception {
        mvc.perform(get("/api/produits/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nom").value("Souris de test"));
        mvc.perform(get("/api/produits/999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/produits/0")).andExpect(status().isBadRequest());
    }

    @Test void formatEtValidationDeLaCommande() throws Exception {
        mvc.perform(post("/api/commandes").contentType(MediaType.TEXT_PLAIN).content("bonjour"))
            .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content("{"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nom":"","email":"test@example.com","produitId":1,"quantite":1}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test void commandeValideDecrementeLeStock() throws Exception {
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(COMMANDER))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.commandeId", greaterThan(0)));
        mvc.perform(get("/api/produits/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(3));
    }

    @Test void stockInsuffisantEtProduitAbsent() throws Exception {
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(COMMANDER))
            .andExpect(status().isCreated()); // stock 5 -> 3
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nom":"Test","email":"test@example.com","produitId":1,"quantite":4}
                    """))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nom":"Test","email":"test@example.com","produitId":999,"quantite":1}
                    """))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/produits/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(3));
    }
}
