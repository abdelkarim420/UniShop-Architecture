# Compte rendu technique, évaluation 2

## Point de départ

Le TP UniShop fournit une application Java avec des servlets, des JSP, des modèles et des DAO JDBC. Le catalogue, la recherche, le détail et la commande utilisent MySQL. Les servlets accédaient directement aux DAO et associaient traitement HTTP, validation et accès aux données. Cette organisation rendait difficile la réutilisation des règles pour une seconde interface.

## Réalisation

1. Les classes `ProduitService` et `CommandeService` regroupent les opérations métier. Les servlets JSP délèguent désormais à ces services.
2. Les DAO conservent les requêtes JDBC et la transaction de commande. Les erreurs de produit absent et de stock insuffisant sont représentées par `ErreurCommande`.
3. Deux servlets exposent le catalogue, la recherche, le détail et la création de commande en JSON. Jackson assure la lecture et l’écriture des objets JSON.
4. La version cible Java 17 et Servlet 6.0 pour fonctionner sur Tomcat 10.1. Le pilote MySQL est inclus dans le WAR.
5. Les échanges ont été vérifiés avec un WAR de test et une base H2 en mémoire. La version MySQL a aussi été déployée sous le contexte `UniShop-rest` et son catalogue JSON et sa page JSP ont été consultés.

## Organisation

| Composant | Responsabilité |
| --- | --- |
| `model` | Données des produits |
| `dao` | Requêtes JDBC et transaction de commande |
| `service` | Validation et opérations métier communes |
| `web` | Navigation et formulaires JSP |
| `api` | Requêtes HTTP et réponses JSON |
| `util` | Ouverture de connexion à la base |

Le chemin d’un appel passe de la servlet au service, puis au DAO et à la base. Les pages JSP et l’API utilisent ainsi la même logique de commande. La transaction vérifie le stock, enregistre le client, la commande et sa ligne, puis met à jour le stock.

## Résultats des tests

Les tests HTTP de `tests/api_integration.py` ont été exécutés sur `UniShop-rest-test` avec une base H2 isolée. Ils ont donné les résultats suivants.

| Cas | Résultat observé |
| --- | --- |
| Catalogue et recherche | 200, produit attendu |
| Détail existant | 200 |
| Produit absent ou identifiant nul | 404 ou 400 |
| Format de commande incorrect | 415 |
| JSON mal formé ou données invalides | 400 |
| Commande valide | 201, identifiant créé et stock passé de 5 à 3 |
| Stock insuffisant | 409, stock inchangé |
| Produit absent lors de la commande | 404 |

La page `http://localhost:8080/UniShop-rest/produits` et l’endpoint `http://localhost:8080/UniShop-rest/api/produits` ont affiché les quatre produits MySQL. Les commandes de test ont été effectuées sur H2 afin de préserver les données MySQL.

## Difficultés et solutions

Le WAR initial ne contenait pas le pilote JDBC et avait été compilé pour une version plus récente de l’API Servlet. Le pilote a été ajouté et les sources ont été compilées avec Servlet 6.0. La configuration MySQL a été reprise de l’instance fonctionnelle. Une expression régulière Java du formulaire de commande a également été corrigée pendant la compilation.

## Sources et dépôt

Le code de cette version se trouve dans le dossier `UniShop-Evaluation-2`.  Les WAR locaux contenant la configuration MySQL sont exclus du dépôt.

Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest)
