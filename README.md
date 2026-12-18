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

Consulter le README de chaque dossier `sources`. Pour les évaluations 1 et 2, renseigner les paramètres JDBC de la base locale avant de construire le WAR. Les exemples fournis utilisent des valeurs de démonstration.

Les évaluations 3 et 4 proposent des scripts de test. Les tests de commande utilisent des données isolées. L’évaluation 3 dépend de l’API REST de l’évaluation 2 pour consulter le catalogue réel.

## Dépôt GitHub

[https://github.com/abdelkarim420/UniShop-Architecture](https://github.com/abdelkarim420/UniShop-Architecture)

- [Évaluation 1](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/01-deploiement)
- [Évaluation 2](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/02-rest)
- [Évaluation 3](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/03-soa)
- [Évaluation 4](https://github.com/abdelkarim420/UniShop-Architecture/tree/main/04-microservices)
