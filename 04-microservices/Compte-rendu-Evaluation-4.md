# Compte rendu technique — évaluation 4

## Objectif et point de départ

L’objectif est de faire évoluer UniShop vers une architecture microservices. Le catalogue, les commandes et le stock proviennent des fonctionnalités de l’application initiale et des services métier de l’évaluation 2. Le processus SOA de l’évaluation 3 coordonnait les appels à une API UniShop commune. Cette version répartit les responsabilités entre trois applications Java autonomes.

## Décomposition retenue

| Service | Responsabilité | Données |
| --- | --- | --- |
| Catalogue | Liste, recherche et détail des produits, prix | Base H2 catalogue |
| Stock | Disponibilités, réservations et restitution | Base H2 stock |
| Commandes | Validation, enregistrement, suivi et annulation | Base H2 commandes |

Chaque service possède son point d’entrée Java, son port HTTP et sa base. Les données de démonstration du catalogue et du stock reprennent les quatre produits du SQL initial. Les bases sont créées localement au premier démarrage et conservées sur disque. La migration des données MySQL de l’ancien WAR n’est pas automatisée.

## Schéma et communication

![Schéma de l’architecture](schema-architecture.svg)

Le client appelle les API REST. Pour créer une commande, le service Commandes consulte le prix auprès de Catalogue, enregistre une commande en attente, puis demande une réservation à Stock. Une réservation acceptée permet de confirmer la commande. Stock effectue la diminution dans une transaction locale. L’annulation libère la réservation et marque la commande comme annulée.

Les échanges utilisent HTTP et JSON. Les adresses de Catalogue et Stock sont configurables pour permettre un démarrage séparé. Chaque module Maven produit son propre JAR. Le module `commun` fournit les contrats JSON et les utilitaires HTTP et JDBC.

## Cohérence et choix techniques

Java 17 et le serveur HTTP du JDK limitent les prérequis de la démonstration. Jackson sérialise les contrats et H2 conserve les données de chaque service. Les services communiquent uniquement par leurs API et ne lisent pas les bases des autres.

Les bases indépendantes empêchent une transaction SQL unique couvrant toute la commande. Un UUID identifie donc la demande et la réservation. Une répétition avec les mêmes données reprend la commande en attente ou renvoie la commande confirmée. Une réutilisation de l’UUID avec d’autres données est refusée. Une indisponibilité de Stock laisse la commande en attente pour une reprise explicite avec le même UUID. Une annulation interrompue peut également être répétée.

Le prototype utilise une instance de chaque service. Une exploitation distribuée à plusieurs instances demanderait une coordination supplémentaire des traitements concurrents et une stratégie opérationnelle de reprise des commandes en attente.

## Étapes de réalisation

1. Identifier les responsabilités de catalogue, de gestion des quantités et de commande dans UniShop.
2. Créer les modules Maven et les bases indépendantes.
3. Exposer les opérations REST de chaque domaine.
4. Adapter la création de commande aux appels HTTP vers Catalogue et Stock.
5. Ajouter la reprise par UUID et l’annulation avec restitution du stock.
6. Compiler, démarrer les processus et exécuter les tests sur des bases temporaires.

## Preuves de fonctionnement

La compilation Maven a réussi. Les trois services ont démarré sur les ports 8092, 8093 et 8094. La démonstration a renvoyé quatre produits, un stock initial de 12 pour le produit 1 et un état prêt pour Commandes.

Le script `tests/integration.py` a également réussi sur trois processus et des bases temporaires.

| Cas testé | Résultat observé |
| --- | --- |
| Catalogue et recherche | 200, quatre produits et une souris pour la recherche |
| Création de deux unités | 201, commande confirmée et stock de 12 à 10 |
| Répétition de la demande | 200, stock inchangé |
| UUID réutilisé avec une autre quantité | 409 |
| Stock insuffisant | 409, stock inchangé |
| Produit absent | 404 |
| Quantité invalide | 400 |
| Annulation répétée | 200, stock restitué une seule fois |
| Arrêt de Stock | 503, commande conservée en attente |
| Reprise après redémarrage de Stock | Commande confirmée |
| Redémarrage de Commandes | Commande toujours consultable |

Les tests utilisent des bases temporaires. Les données de démonstration démarrées sur ce poste restent séparées.

## Sources et dépôt

Le dossier `UniShop-Evaluation-4` contient les sources, les tests, les scripts de démarrage et le schéma.

Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/04-microservices](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/04-microservices)
