# UniShop — SOA avec Spring Boot et Camunda 7

Le processus BPMN de commande consomme l’API REST UniShop de l’évaluation 2. Spring Boot lance le serveur HTTP et le starter Camunda 7 déploie le modèle BPMN.

## Prérequis

JDK 17, Maven et une instance de l’API REST Spring Boot de l’évaluation 2 disponible sur `http://localhost:8080` avec sa base MySQL. Python 3 est nécessaire pour les tests HTTP externes.

## Démarrer

Depuis ce dossier dans PowerShell

```powershell
mvn clean package
java -jar target/unishop-orchestration-1.0.0.jar
```

On peut également lancer `mvn spring-boot:run`. Dans Eclipse, importer le dossier avec File → Import → Maven → Existing Maven Projects, puis exécuter `tn.unishop.soa.Main` comme Java Application.

Le serveur écoute sur `http://127.0.0.1:8091`. Les variables `UNISHOP_PORT` et `UNISHOP_API_BASE` permettent de changer le port et l’adresse de l’API. L’adresse par défaut de l’API est `http://localhost:8080/api` (contexte racine de l’application Spring Boot de l’évaluation 2).

## Appeler le processus

Cet exemple crée une commande dans la base utilisée par UniShop.

```powershell
$demande = @{ nom = 'Client test'; email = 'client@example.org'; produitId = 1; quantite = 1 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8091/processus/commandes' -ContentType 'application/json' -Body $demande
```

`GET /health` indique que l’application répond. Le processus retourne 201 pour une commande créée, 400 pour une demande invalide, 404 pour un produit absent, 409 pour un refus et 502 en cas d’échec du service distant. Vérifier le résultat dans UniShop avant de relancer une création dont la réponse a été perdue.

## Tests

```powershell
mvn test
mvn package
python tests/processus_http.py
python tests/catalogue_reel.py
```

Les tests Maven démarrent Spring Boot et Camunda 7 avec un client simulé. Le test HTTP lance le JAR sur un port temporaire avec une API simulée. Le dernier script nécessite le catalogue UniShop réel et ne crée aucune commande.
