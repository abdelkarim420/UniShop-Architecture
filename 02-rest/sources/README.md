# UniShop, évaluation 2

Cette version reprend les modèles, les DAO, la base MySQL et les pages JSP du TP UniShop. Les interfaces Web et REST utilisent les mêmes services métier. Java 17 et Tomcat 10.1 sont utilisés.

## Construction

Avec Maven et un JDK 17, lancer `mvn clean package` à la racine du projet. Le WAR est produit dans `target/UniShop.war`. Configurer `src/main/resources/db.properties` avec les paramètres de la base locale avant la construction. Le fichier fourni contient des valeurs de démonstration. Ne pas publier de mot de passe dans le dépôt.

Sur ce poste, `python build-local.py` permet aussi de construire avec les dépendances déjà présentes dans le cache Maven. L’option `--db-properties-from-war CHEMIN` reprend la configuration d’un WAR local existant. Le résultat se trouve dans `target-local/UniShop-rest.war`.

## API

Les chemins suivants sont relatifs au contexte du WAR, par exemple `http://localhost:8080/UniShop-rest`.

| Méthode | Chemin | Résultat |
| --- | --- | --- |
| GET | `/api/produits` | Catalogue JSON, statut 200 |
| GET | `/api/produits?q=souris` | Recherche par nom ou catégorie |
| GET | `/api/produits/1` | Détail du produit, statut 200 ou 404 |
| POST | `/api/commandes` | Création d’une commande, statut 201 avec `commandeId` |

Le corps de la commande est un objet JSON contenant `nom`, `email`, `produitId` et `quantite`. Une demande invalide retourne 400, un produit absent 404, un stock insuffisant 409 et un format non JSON 415. Une commande valide enregistre des données et réduit le stock.

## Tests HTTP isolés

Construire avec `python build-local.py --test-db`, puis déployer `target-local/UniShop-rest-test.war` dans Tomcat. Exécuter `python tests/api_integration.py`. Le WAR de test utilise une base H2 en mémoire initialisée avec un produit. Chaque exécution des tests de commande nécessite une instance de test fraîche. Retirer ensuite ce contexte de Tomcat.

Le rapport de réalisation se trouve dans `Compte-rendu-Evaluation-2.md`.
