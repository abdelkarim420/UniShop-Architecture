package tn.unishop.soa;

import java.io.IOException;
import java.util.Optional;
import org.camunda.bpm.engine.RepositoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessusSpringBootTest {
    @Autowired MockMvc mvc;
    @Autowired RepositoryService repository;
    @MockBean UniShopClient client;
    private static final String DEMANDE = """
        {"nom":"Client test","email":"test@example.org","produitId":1,"quantite":2}
        """;

    private org.springframework.test.web.servlet.ResultActions envoyer(String json) throws Exception {
        return mvc.perform(post("/processus/commandes").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test void processusDeploieParLeStarter() {
        assertThat(repository.createProcessDefinitionQuery().processDefinitionKey("commandeUniShop").count()).isPositive();
    }

    @Test void commandeConfirmee() throws Exception {
        when(client.stock(1)).thenReturn(Optional.of(5));
        when(client.commander("Client test", "test@example.org", 1, 2)).thenReturn(Optional.of(42L));
        envoyer(DEMANDE).andExpect(status().isCreated()).andExpect(jsonPath("$.statut").value("COMMANDEE"))
            .andExpect(jsonPath("$.commandeId").value(42)).andExpect(jsonPath("$.instanceId").isNotEmpty());
    }

    @Test void stockInsuffisant() throws Exception {
        when(client.stock(1)).thenReturn(Optional.of(1));
        envoyer(DEMANDE).andExpect(status().isConflict()).andExpect(jsonPath("$.statut").value("STOCK_INSUFFISANT"));
        verify(client, never()).commander(anyString(), anyString(), anyInt(), anyInt());
    }

    @Test void produitAbsent() throws Exception {
        when(client.stock(1)).thenReturn(Optional.empty());
        envoyer(DEMANDE).andExpect(status().isNotFound()).andExpect(jsonPath("$.statut").value("PRODUIT_INTROUVABLE"));
    }

    @Test void demandeInvalide() throws Exception {
        envoyer("{}").andExpect(status().isBadRequest());
        envoyer("{").andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test void serviceIndisponible() throws Exception {
        when(client.stock(1)).thenThrow(new IOException("Service indisponible"));
        envoyer(DEMANDE).andExpect(status().isBadGateway()).andExpect(jsonPath("$.statut").value("SERVICE_INDISPONIBLE"));
    }
}
