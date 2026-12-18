# UniShop, évaluation 3

Ce projet orchestre le processus de commande avec Flowable et l’API REST de l’évaluation 2. Le modèle exécutable se trouve dans `src/main/resources/processes/commande-unishop.bpmn20.xml`. Il peut être ouvert dans un éditeur compatible BPMN 2.0.

## Démarrage sous Windows

Prérequis de compilation et de test

- JDK 17, Maven et Python 3
- UniShop REST déployé dans Tomcat et sa base disponible

Depuis ce dossier, lancer les commandes suivantes dans PowerShell.

```powershell
mvn clean package
java -cp "target\classes;target\dependency\*" tn.unishop.soa.Main
```

Si Maven est installé dans le dossier `tools` du workspace, la première commande peut être remplacée par `..\tools\apache-maven-3.9.9\bin\mvn.cmd clean package`.

Le moteur écoute sur `http://127.0.0.1:8091`. Par défaut, il appelle `http://localhost:8080/UniShop-rest/api`. Les variables `UNISHOP_API_BASE` et `UNISHOP_PORT` permettent de modifier ces adresses avant le démarrage.

## Exécuter une commande

Cet exemple crée une commande réelle et diminue le stock dans la base utilisée par UniShop.

```powershell
$demande = @{ nom = 'Client test'; email = 'client@example.org'; produitId = 1; quantite = 1 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8091/processus/commandes' -ContentType 'application/json' -Body $demande
```

`GET /health` indique que le moteur est prêt. `POST /processus/commandes` retourne 201 pour une commande créée, 400 pour une demande invalide, 404 pour un produit absent, 409 pour un stock insuffisant ou un refus et 502 en cas d’échec d’un service. Une réponse 502 après l’envoi de la commande nécessite de vérifier le résultat dans UniShop avant toute nouvelle tentative.

## Tests

Après la compilation, lancer les tests suivants depuis ce dossier.

```powershell
python tests/processus_http.py
python tests/catalogue_reel.py
```

Le premier lance une API simulée et teste la création de commande sans modifier MySQL. Le second nécessite UniShop REST et vérifie les parcours de refus avec le catalogue réel. Les deux scripts démarrent et arrêtent leur propre moteur temporaire.

Le compte rendu et les choix architecturaux figurent dans `Compte-rendu-Evaluation-3.md`.
