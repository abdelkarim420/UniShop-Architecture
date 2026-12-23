# UniShop, évaluation 2 — API REST Spring Boot

Cette version corrige l'API REST : les servlets écrits à la main sont remplacés par des **`@RestController`**, et les DAO JDBC par des **Repository Spring Data JPA**. La logique métier reste dans `service`, et la base MySQL `unishop_db` conserve exactement le même schéma (`database/unishop_db.sql`). La version historique Servlets/JSP/JDBC est conservée dans `01-deploiement`.

## Architecture

```
HTTP JSON → controller (@RestController) → service (@Service, @Transactional)
                                         → repository (JpaRepository) → MySQL unishop_db
```

| Paquet | Rôle |
| --- | --- |
| `controller` | Routes REST, lecture/écriture JSON et codes HTTP (`@RestController`, `@RequestBody`, `@RestControllerAdvice`) |
| `service` | Validation et transaction métier, sans code HTTP ni JDBC |
| `repository` | Interfaces Spring Data JPA (`JpaRepository`) et verrouillage pessimiste du stock |
| `entity` | Entités JPA mappées sur les tables `Produit`, `Client`, `Commande`, `LigneCommande` |

## Construction et exécution

JDK 17 et Maven. Depuis ce dossier :

```powershell
mvn clean package
java -jar target/unishop-rest-1.0.0.jar
```

Le serveur écoute sur `http://localhost:8080` (variable `UNISHOP_PORT` pour changer le port). Les paramètres de la base MySQL sont lus depuis `src/main/resources/application.properties` et peuvent être surchargés par `DB_URL`, `DB_USER` et `DB_PASSWORD` :

```powershell
$env:DB_PASSWORD = 'votre_mot_de_passe'
mvn spring-boot:run
```

`spring.jpa.hibernate.ddl-auto=none` : Hibernate ne crée ni ne modifie les tables, le schéma vient de `database/unishop_db.sql`.

## API

| Méthode | Chemin | Résultat |
| --- | --- | --- |
| GET | `/api/produits` | Catalogue JSON, statut 200 |
| GET | `/api/produits?q=souris` | Recherche par nom ou catégorie |
| GET | `/api/produits/1` | Détail du produit, statut 200 ou 404 |
| POST | `/api/commandes` | Création d'une commande, statut 201 avec `commandeId` |

Le corps de la commande est un objet JSON contenant `nom`, `email`, `produitId` et `quantite`. Une demande invalide retourne 400, un produit absent 404, un stock insuffisant 409 et un format non JSON 415. Une commande valide enregistre le client, la commande et sa ligne, puis réduit le stock dans une seule transaction. Les erreurs sont renvoyées au format `{"erreur": "..."}`.

## Tests

```powershell
mvn test
```

`ApiIntegrationTest` vérifie tous les cas HTTP sur une base H2 en mémoire initialisée par `src/test/resources/unishop-test.sql`. Pour tester l'application lancée avec le profil de test H2 :

```powershell
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:h2:mem:unishop_rest_test;DB_CLOSE_DELAY=-1;MODE=MySQL --spring.datasource.driver-class-name=org.h2.Driver --spring.datasource.username=sa --spring.datasource.password= --spring.sql.init.mode=always --spring.sql.init.schema-locations=classpath:unishop-test.sql"
python tests/api_integration.py
```

Le rapport de réalisation se trouve dans `Compte-rendu-Evaluation-2.md`.
