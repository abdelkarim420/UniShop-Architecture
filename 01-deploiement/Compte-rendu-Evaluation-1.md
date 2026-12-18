# Compte rendu technique - évaluation 1

## Objectif

Déployer l’application Web Java UniShop sur Apache Tomcat et vérifier le catalogue et les échanges avec MySQL.

## Environnement et réalisation

Le poste utilise Windows, Java 17, Tomcat 10.1 et MySQL. Le code initial emploie des servlets Jakarta, des JSP/JSTL et JDBC. La base `unishop_db` est initialisée avec le script SQL fourni.

1. Préparer la base et adapter les paramètres JDBC de l’application.
2. Construire le WAR avec Maven et inclure le pilote MySQL.
3. Déployer le WAR dans Tomcat sous le contexte `/UniShop`.
4. Ouvrir `http://localhost:8080/UniShop/` et vérifier le catalogue.

Le gestionnaire Tomcat a affiché le contexte `/UniShop` actif. La page d’accueil de Tomcat et la ligne de déploiement sont conservées dans les preuves.

## Difficultés rencontrées

Le service `Tomcat10` a signalé un accès refusé au démarrage. Le lancement en console a aussi montré que le chemin configuré vers la JVM était introuvable. Java était installé sous Eclipse Adoptium. Le service `Tomcat101` a ensuite été démarré et son état est passé à RUNNING. Le port 8080 était occupé par ce service.

Une première tentative de consultation de l’application a produit une erreur HTTP 500 liée à l’absence du pilote MySQL `com.mysql.cj.jdbc.Driver`. Le WAR a été reconstruit avec le pilote JDBC et une version de l’API Servlet compatible avec Tomcat 10.1. La connexion à la base a été vérifiée lors des étapes suivantes.

## Résultat et preuves

La page Tomcat a confirmé son installation. Le gestionnaire a affiché `/UniShop` en vert. Les captures fournies sont placées dans le dossier `preuves`. Le catalogue et l’API de la version refactorisée ont été vérifiés pendant l’évaluation 2.

## Sources

Le dossier `sources` contient le code initial avec une cible Servlet 6.0 adaptée à Tomcat 10.1. Avant la construction, renseigner `src/main/resources/db.properties` pour la base locale. Le script SQL se trouve dans `database`. Le WAR se construit avec `mvn clean package`.

Dépôt GitHub : [https://github.com/abdelkarim420/UniShop-Architecture/tree/main/01-deploiement](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/01-deploiement)
