# Socle Maven du module RAG

Ce module prépare les dépendances Spring AI 2.0.3, Ollama et pgvector dans
le réacteur Maven Mind Ops, avec Java 21 et Spring Boot 4.1.1 hérités du
parent. Il ne contient pas encore d'implémentation et n'est pas assemblé dans
`core-service` : il n'active ni modèle ni stockage.

Depuis la racine du dépôt, vérifier le module avec Java 21 :

```powershell
.\mvnw.cmd -pl rag-service -am test-compile --batch-mode --no-transfer-progress
```

Le socle ne valide pas à lui seul T12 ni les prérequis de T13. Le choix du
modèle, les sources et les droits, la politique de rédaction et les flux
doivent être approuvés avant l'ingestion. L'indexation, la recherche et la
génération restent hors de ce changement. Le module `spring-ai-vector-store-advisor`
du modèle de POM n'est pas ajouté : son besoin sera évalué lors de la recherche
ou de la génération.
