# Socle Maven du module RAG

Ce module prépare les dépendances Spring AI 2.0.3, Ollama et pgvector dans
le réacteur Maven Mind Ops, avec Java 21 et Spring Boot 4.1.1 hérités du
parent. Il ne contient pas encore d'implémentation métier et n'est pas assemblé dans
`core-service` : il n'active ni modèle ni stockage.

Depuis la racine du dépôt, vérifier le module avec Java 21 :

```powershell
.\mvnw.cmd -pl rag-service -am test-compile --batch-mode --no-transfer-progress
```

Le test de contexte démarre Spring Boot et vérifie les composants Ollama et
pgvector avec un `JdbcTemplate` simulé et sans service Ollama. L'initialisation
du schéma et le téléchargement de modèles sont désactivés. Un second test
vérifie l'échange HTTP d'embedding avec un serveur Ollama simulé sur une
adresse locale éphémère :

```powershell
.\mvnw.cmd -pl rag-service -am test --batch-mode --no-transfer-progress
```

Deux tests d'intégration distincts sont ignorés par défaut. Ils utilisent
uniquement des textes synthétiques et ne téléchargent pas de modèle :

- Ollama : installer au préalable un modèle d'embeddings et démarrer Ollama sur
  `127.0.0.1:11434`, puis définir `MINDOPS_TEST_OLLAMA_MODEL` avec son nom.
  Le test échoue si le modèle ou le service est indisponible.
- pgvector : utiliser une base PostgreSQL **locale de test dédiée** sur laquelle
  l'extension `vector` est déjà installée. Définir `MINDOPS_TEST_PGVECTOR_URL`
  sous la forme `jdbc:postgresql://127.0.0.1:5432/nom_base`,
  `MINDOPS_TEST_PGVECTOR_USER` et `MINDOPS_TEST_PGVECTOR_PASSWORD` via
  l'environnement ; ne jamais versionner ces valeurs. Le test utilise une
  table temporaire supprimée à la fermeture de sa connexion.

Pour les lancer séparément, définir les variables correspondantes dans le
processus courant puis exécuter :

```powershell
.\mvnw.cmd -pl rag-service '-Dtest=OllamaLocalIntegrationTest' test --batch-mode --no-transfer-progress
.\mvnw.cmd -pl rag-service '-Dtest=PgvectorLocalIntegrationTest' test --batch-mode --no-transfer-progress
```

Les tests sont ignorés si leur variable d'activation est absente ; un test
ignoré ne valide pas l'intégration. Le test de contexte ne prouve pas une
connexion aux services ni leur compatibilité opérationnelle. Le serveur HTTP
simulé ne démontre pas non plus le fonctionnement d'un modèle Ollama réel.

Le socle ne valide pas à lui seul T12 ni les prérequis de T13. Le choix du
modèle, les sources et les droits, la politique de rédaction et les flux
doivent être approuvés avant l'ingestion. L'indexation, la recherche et la
génération restent hors de ce changement. Le module `spring-ai-vector-store-advisor`
du modèle de POM n'est pas ajouté : son besoin sera évalué lors de la recherche
ou de la génération.
