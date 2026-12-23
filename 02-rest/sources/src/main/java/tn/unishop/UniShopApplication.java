package tn.unishop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Point d'entrée Spring Boot : serveur HTTP embarqué, injection et configuration JPA. */
@SpringBootApplication
public class UniShopApplication {
    public static void main(String[] args) {
        SpringApplication.run(UniShopApplication.class, args);
    }
}
