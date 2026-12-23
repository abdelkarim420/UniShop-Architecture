# Rendu UniShop — Architecture logicielle

Les quatre évaluations sont organisées dans l’ordre de l’énoncé.

| Évaluation | Compte rendu | Sources et preuves |
| --- | --- | --- |
| 1 — Déploiement | [PDF](01-deploiement/Compte-rendu-Evaluation-1.pdf) | [Dossier](01-deploiement/) |
| 2 — Refactoring et REST | [PDF](02-rest/Compte-rendu-Evaluation-2.pdf) | [Dossier](02-rest/) |
| 3 — SOA et BPMN | [PDF](03-soa/Compte-rendu-Evaluation-3.pdf) | [Dossier](03-soa/) |
| 4 — Microservices | [PDF](04-microservices/Compte-rendu-Evaluation-4.pdf) | [Dossier](04-microservices/) |

Chaque dossier contient les sources, le compte rendu modifiable et les preuves. Les résultats de compilation et de test se trouvent dans `preuves`. Les captures Tomcat de l’évaluation 1 sont conservées dans leur format d’origine.

## Exécution

Consulter le README de chaque dossier `sources`. JDK 17 et Maven sont requis.

- **Évaluation 1** (`01-deploiement`) : version historique Servlets/JSP/JDBC à déployer en WAR sur Tomcat 10.1 avec la base MySQL `unishop_db.sql`.
- **Évaluation 2** (`02-rest/sources`) : application **Spring Boot 3.3.4** (`@RestController`, `@Service`, `JpaRepository`, entités JPA) lancée avec `mvn spring-boot:run` ou `java -jar`. Elle écoute sur `http://localhost:8080` (contexte racine) et utilise la base MySQL inchangée `unishop_db.sql` (paramètres dans `application.properties`, surchargeables via `DB_URL`, `DB_USER`, `DB_PASSWORD`).
- **Évaluation 3** (`03-soa/sources`) : **Camunda 7.22.0** (`camunda-bpm-spring-boot-starter`) sur Spring Boot 3.3.4, port 8091. Démarrer d’abord l’API de l’évaluation 2, puis lancer `tn.unishop.soa.Main` ou `mvn spring-boot:run`.
- **Évaluation 4** (`04-microservices/sources`) : suivre le README du dossier.

Les évaluations 2, 3 et 4 proposent des scripts de test. Les tests de commande utilisent des données isolées. L’évaluation 3 dépend de l’API REST de l’évaluation 2 (`http://localhost:8080/api`) pour consulter le catalogue réel.

## Dépôt GitHub

[https://github.com/abdelkarim420/UniShop-Architecture](https://github.com/abdelkarim420/UniShop-Architecture)

- [Évaluation 1](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/01-deploiement)
- [Évaluation 2](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest)
- [Évaluation 3](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa)
- [Évaluation 4](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/04-microservices)
