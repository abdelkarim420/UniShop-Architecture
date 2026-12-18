# Compte rendu technique, évaluation 3

## Objectif et point de départ

L’évaluation 3 fait évoluer UniShop vers une architecture orientée services. L’application refactorisée de l’évaluation 2 expose le catalogue et la création de commandes via une API REST. Le présent projet réutilise cette API et ajoute un processus de commande exécutable en BPMN 2.0.

## Architecture retenue

```mermaid
flowchart LR
    C[Client] -->|POST JSON| O[Orchestrateur Flowable]
    O -->|GET produit| A[API REST UniShop]
    O -->|POST commande| A
    A --> S[Services métier]
    S --> D[DAO JDBC]
    D --> B[(MySQL)]
```

L’orchestrateur coordonne les appels et choisit le parcours à suivre. UniShop conserve les règles métier et l’accès aux données. Le moteur Flowable exécute le fichier BPMN et les tâches Java réalisent les échanges HTTP. Le serveur HTTP Java expose le point d’entrée du processus sur le port 8091.

## Réalisation et logique du processus

1. Le client transmet son nom, son adresse électronique, l’identifiant du produit et la quantité.
2. Le point d’entrée valide les données et démarre le processus `commandeUniShop`.
3. La tâche `ConsulterProduit` appelle `GET /api/produits/{id}`.
4. Une passerelle termine le processus si le produit est absent ou si le stock est insuffisant.
5. Sinon, `CreerCommande` appelle `POST /api/commandes`. Une seconde passerelle distingue la commande créée du refus retourné par UniShop.
6. Le point d’entrée renvoie le statut métier et l’identifiant de l’instance, ainsi que celui de la commande lorsqu’elle est créée.

Le modèle est dans `src/main/resources/processes/commande-unishop.bpmn20.xml`. Les coordonnées graphiques BPMN DI permettent son affichage dans un éditeur compatible. Les classes de coordination et le client HTTP se trouvent dans `src/main/java/tn/unishop/soa`.

## Principes SOA et choix techniques

- **Contrat de service** — les échanges utilisent des ressources HTTP et des objets JSON définis par l’API de l’évaluation 2.
- **Réutilisation** — l’orchestrateur consomme les opérations existantes sans accéder directement à MySQL.
- **Séparation des responsabilités** — le processus décrit l’ordre des opérations et les décisions. Les services UniShop vérifient et enregistrent les commandes.
- **Couplage limité** — l’intégration dépend des chemins et des réponses de l’API. L’adresse de base est configurable.
- **Orchestration** — Flowable exécute les tâches et les passerelles du modèle. Java 17 fournit le client et le serveur HTTP, Jackson traite le JSON et H2 conserve temporairement l’historique du moteur.

Flowable a été choisi pour exécuter directement le modèle BPMN dans un programme Java. La base H2 en mémoire simplifie la démonstration locale. L’historique du moteur disparaît à son arrêt.

## Difficultés et solutions

Le stock peut changer entre la consultation et la création. Le processus traite donc aussi le refus de la création retourné par l’API. Les erreurs de communication produisent une réponse 502. Si la réponse à une création est perdue, le résultat doit être vérifié dans UniShop avant une nouvelle tentative pour éviter un doublon. Une exécution durable avec reprise automatique demanderait une persistance et un mécanisme d’idempotence adaptés.

La compilation Maven produit les classes et copie les dépendances dans `target/dependency`. Le modèle BPMN et ses tâches ont été chargés et exécutés pendant les tests.

## Preuves de fonctionnement

Les tests ont été exécutés sur ce poste après compilation avec Java 17.

| Vérification | Résultat observé |
| --- | --- |
| Compilation Maven | Réussie |
| Commande sur API simulée | 201, identifiant retourné et stock passé de 5 à 3 |
| Stock insuffisant | 409, aucune commande supplémentaire |
| Produit absent | 404 |
| Demande invalide | 400 |
| Refus de création simulé | 409 |
| Service produit indisponible simulé | 502 |
| Catalogue UniShop réel | 200, quatre produits consultés |
| Processus avec catalogue réel | 409 pour stock insuffisant et 404 pour produit absent |

Les tests automatisés se trouvent dans `tests/processus_http.py` et `tests/catalogue_reel.py`. La création réussie a été testée sur une API simulée. Les vérifications sur le catalogue réel n’ont créé aucune commande.

## Code source et dépôt

Le dossier `UniShop-Evaluation-3` contient le code, le modèle BPMN, les tests et ce compte rendu. L’API consommée appartient à `UniShop-Evaluation-2`.

Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa)
