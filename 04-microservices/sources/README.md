# UniShop — évaluation 4

Trois microservices Java 17 communiquent par HTTP et JSON. Chaque service possède son processus et sa base H2. Le projet adapte les fonctionnalités de l’évaluation 2 et reprend les quatre produits du SQL initial.

## Construire et démarrer

Prérequis pour la construction et les tests

- JDK 17
- Maven
- Python 3 pour les tests automatisés

Depuis ce dossier, exécuter dans PowerShell.

```powershell
mvn clean package
.\demarrer.ps1
```

Sur ce poste, Maven est aussi disponible avec `..\tools\apache-maven-3.9.9\bin\mvn.cmd clean package`.

| Service | Adresse | Exemple |
| --- | --- | --- |
| Catalogue | http://127.0.0.1:8092 | [Produits](http://127.0.0.1:8092/produits) |
| Stock | http://127.0.0.1:8093 | [Stock du produit 1](http://127.0.0.1:8093/stocks/1) |
| Commandes | http://127.0.0.1:8094 | [État du service](http://127.0.0.1:8094/health) |

Le script démarre les trois processus en arrière-plan. Les journaux et les bases se trouvent dans `data`, séparés par service. Pour arrêter les processus lancés par le script, exécuter `.\arreter.ps1`.

## Exemple de commande

Cet appel crée une commande dans la base locale des microservices et réserve deux unités du produit 1.

```powershell
$id = [guid]::NewGuid().ToString()
$demande = @{ id = $id; nom = 'Client test'; email = 'client@example.org'; produitId = 1; quantite = 2 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8094/commandes' -ContentType 'application/json' -Body $demande
Invoke-RestMethod -Uri "http://127.0.0.1:8094/commandes/$id"
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8094/commandes/$id/annuler"
```

Réutiliser le même UUID et les mêmes données pour reprendre une demande après une indisponibilité. Une demande répétée ne réserve pas le stock une seconde fois.

## Interfaces

| Service | Méthode et chemin | Fonction |
| --- | --- | --- |
| Catalogue | `GET /produits`, `GET /produits?q=souris` | Liste et recherche |
| Catalogue | `GET /produits/{id}` | Détail et prix |
| Stock | `GET /stocks/{id}` | Quantité disponible |
| Stock | `POST /reservations` | Réservation avec `id`, `produitId`, `quantite` |
| Stock | `POST /reservations/{id}/annuler` | Libération de la réservation |
| Commandes | `POST /commandes` | Création avec UUID, nom, e-mail, produit et quantité |
| Commandes | `GET /commandes/{id}` | Consultation du statut |
| Commandes | `POST /commandes/{id}/annuler` | Annulation et restitution du stock |

Les routes `/health` indiquent que les processus répondent. Une création renvoie 201, une répétition confirmée 200, une demande invalide 400, un produit absent 404, un conflit 409 et une indisponibilité distante 503.

## Tests

```powershell
python tests/integration.py
```

Le test lance trois processus sur des ports temporaires avec des bases temporaires. Il vérifie la recherche, la commande, le stock, les répétitions, les refus, l’annulation, la reprise après arrêt du stock et la persistance après redémarrage. Il ne modifie pas les données de démonstration dans `data/`.

Le [schéma architectural](schema-architecture.svg) et le [compte rendu](Compte-rendu-Evaluation-4.md) présentent les choix réalisés.

## Configuration

Chaque module se compile dans le réacteur Maven. Les classes et dépendances se trouvent dans `<module>/target/classes` et `<module>/target/dependency`. Les ports peuvent être définis par `UNISHOP_CATALOGUE_PORT`, `UNISHOP_STOCK_PORT` et `UNISHOP_COMMANDES_PORT`. Le service Commandes accepte `UNISHOP_CATALOGUE_URL` et `UNISHOP_STOCK_URL`. Chaque processus peut utiliser son propre répertoire `UNISHOP_DATA_DIR`.

Cette démonstration utilise des données initiales locales. Elle ne synchronise pas automatiquement les bases de l’ancien WAR UniShop.
