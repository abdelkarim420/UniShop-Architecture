# Compte rendu technique - évaluation 3

## Objectif

L’évaluation 3 orchestre le processus de commande UniShop avec BPMN 2.0. L’application utilise Spring Boot 3.3.4 et le starter Camunda 7.22.0 (`camunda-bpm-spring-boot-starter`) pour exécuter le processus et appeler l’API REST de l’évaluation 2.

## Architecture retenue

```mermaid
flowchart LR
    C[Client] -->|POST JSON| O[Spring Boot et Camunda 7]
    O -->|GET produit| A[API REST UniShop]
    O -->|POST commande| A
    A --> S[Services métier]
    S --> R[Repository JPA]
    R --> B[(MySQL)]
```

Spring Boot démarre le serveur HTTP et configure le moteur Camunda 7 grâce au module `camunda-bpm-spring-boot-starter`. Le starter déploie automatiquement le modèle placé dans `src/main/resources/processes`. Le client REST et les tâches Java (`JavaDelegate`) sont des composants Spring injectés dans le processus.

## Logique du processus

1. Le client envoie le nom, l’adresse électronique, le produit et la quantité.
2. Le contrôleur Spring valide la demande et démarre `commandeUniShop`.
3. La tâche `ConsulterProduit` appelle `GET /api/produits/{id}`.
4. Une passerelle termine le processus si le produit est absent ou si le stock est insuffisant.
5. Sinon, `CreerCommande` appelle `POST /api/commandes`. Une seconde passerelle traite le résultat.
6. Le contrôleur renvoie le statut, l’identifiant de l’instance et celui de la commande créée.

Le fichier `src/main/resources/processes/commande-unishop.bpmn20.xml` contient le modèle exécutable et ses coordonnées graphiques BPMN DI. Les tâches utilisent les expressions Spring `consulterProduit` et `creerCommande`.

## Choix techniques et principes SOA

- **Contrat de service** — l’orchestrateur consomme les ressources HTTP et JSON de l’évaluation 2.
- **Réutilisation** — les règles de commande et les données MySQL restent dans UniShop.
- **Séparation des responsabilités** — le contrôleur reçoit les demandes, le modèle BPMN coordonne les étapes et le client HTTP réalise les appels.
- **Spring Boot** — le starter web fournit le serveur HTTP et l’injection de dépendances. Le starter Camunda 7 configure le moteur BPMN et son historique.
- **Persistance de démonstration** — H2 en mémoire conserve l’historique du moteur pendant son exécution.

## Difficultés et solutions

Le stock peut changer entre la consultation et la commande. Le processus traite aussi un refus retourné par l’API lors de la création. Une erreur de communication retourne 502. Si la réponse à une création est perdue, il faut vérifier la commande avant de réessayer.

## Preuves de fonctionnement

| Vérification | Résultat observé |
| --- | --- |
| Maven et Spring Boot | Compilation et JAR exécutables réussis |
| Tests Spring Boot et Camunda 7 | 6 réussis, modèle BPMN déployé |
| Commande sur API simulée | 201, stock passé de 5 à 3 |
| Stock insuffisant ou refus | 409 |
| Produit absent | 404 |
| Demande invalide | 400 |
| Service produit indisponible | 502 |
| Catalogue UniShop local | HTTP 200, quatre produits lors de la dernière vérification |
| Processus avec catalogue réel | 409 pour stock insuffisant et 404 pour produit absent |

Les preuves se trouvent dans `preuves`. Les tests de création utilisent une API simulée et ne modifient pas MySQL. Le test `catalogue_reel.py` a réussi sans créer de commande. Une erreur HTTP 500 d’accès aux données avait été observée avant cette vérification réussie.

## Sources et exécution

Le projet Maven se trouve dans `sources`. Importer le dossier dans Eclipse avec Maven → Existing Maven Projects, puis lancer `Main` comme application Java ou exécuter `mvn spring-boot:run`. Les instructions détaillées figurent dans le README du projet.

Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa)
