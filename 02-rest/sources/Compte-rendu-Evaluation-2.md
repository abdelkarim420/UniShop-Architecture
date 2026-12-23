# Compte rendu technique, évaluation 2 (version corrigée Spring Boot)

## Point de départ

Le TP UniShop fournissait une application Java avec des servlets, des JSP, des modèles et des DAO JDBC. La première version de l'évaluation 2 avait ajouté deux servlets JSON (`ProduitsApiServlet`, `CommandesApiServlet`) au-dessus des services métier. Cette organisation respectait la séparation des couches, mais l'API REST restait écrite avec l'API Servlet bas niveau (`doGet`/`doPost`, parsing manuel du chemin, gestion manuelle du JSON et des codes HTTP) et l'accès aux données utilisait du JDBC explicite.

## Correction apportée

L'API REST de l'évaluation 2 est désormais une application **Spring Boot 3.3.4** utilisant les abstractions attendues pour une API REST :

1. **`controller` — `@RestController`** : `ProduitController` et `CommandeController` remplacent les deux `ApiServlet`. Les annotations `@GetMapping`, `@PostMapping`, `@PathVariable`, `@RequestParam` et `@RequestBody` décrivent la ressource ; Spring et Jackson gèrent le routage et la sérialisation. `ApiExceptionHandler` (`@RestControllerAdvice`) centralise la traduction des erreurs en JSON et en codes HTTP.
2. **`service` — `@Service`** : `ProduitService` et `CommandeService` conservent les règles métier et la validation. `CommandeService.enregistrer` est annoté `@Transactional`.
3. **`repository` — Spring Data JPA** : `ProduitRepository`, `ClientRepository`, `CommandeRepository` et `LigneCommandeRepository` remplacent les DAO JDBC. Les requêtes standards sont générées par Spring Data ; la recherche utilise `@Query` et la sécurisation du stock utilise `@Lock(PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`).
4. **`entity` — JPA/Hibernate** : les classes `Produit`, `Client`, `Commande`, `LigneCommande` (clé composite `LigneCommandeId`) mappent les tables existantes de `unishop_db.sql`. Aucune modification du schéma : `spring.jpa.hibernate.ddl-auto=none`.
5. **Serveur embarqué** : le projet produit un JAR exécutable (`java -jar`) avec Tomcat embarqué, au lieu d'un WAR à déployer manuellement. La version Servlets/JSP/JDBC d'origine reste consultable dans `01-deploiement`.

## Organisation

| Composant | Responsabilité |
| --- | --- |
| `controller` | Endpoints REST, JSON et codes HTTP |
| `service` | Validation et transaction de commande |
| `repository` | Accès aux données via Spring Data JPA |
| `entity` | Modèle persistant mappé sur MySQL |

Le chemin d'un appel est : contrôleur → service → repository → base. Les règles de validation et le contrat HTTP (chemins, statuts, format d'erreur) sont inchangés par rapport à la version précédente.

## Résultats des tests

`mvn test` exécute `ApiIntegrationTest` sur une base H2 en mémoire isolée (`src/test/resources/unishop-test.sql`) :

| Cas | Résultat attendu et vérifié |
| --- | --- |
| Catalogue et recherche | 200, produit attendu |
| Détail existant | 200 |
| Produit absent ou identifiant nul | 404 ou 400 |
| Format de commande incorrect | 415 |
| JSON mal formé ou données invalides | 400 |
| Commande valide | 201, `commandeId` > 0, stock 5 → 3 |
| Stock insuffisant | 409, stock inchangé |
| Produit absent lors de la commande | 404 |

Le script `tests/api_integration.py` permet de vérifier les mêmes échanges sur une instance lancée avec le profil H2 de test.

## Différence avec les servlets

Un contrôleur Spring remplit le même rôle qu'un servlet HTTP, mais le développeur ne code plus le protocole : le `DispatcherServlet` fourni par Spring assure le routage, la désérialisation JSON, la négociation du type de contenu et l'envoi des réponses. Le `@RestController` déclare uniquement la ressource et son comportement.

## Sources et dépôt

Le code de cette version se trouve dans le dossier `02-refactoring-rest`. Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest)
