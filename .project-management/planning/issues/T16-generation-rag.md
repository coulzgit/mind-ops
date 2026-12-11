# T16 — Générer une réponse RAG avec citations

## Objectif
Exposer une réponse basée sur le contexte autorisé, ou un refus explicite.

## Inclus
Port de modèle, orchestration Spring AI selon T12, API de question, citations, limites et traitement des erreurs.

## Exclus
Interface Vue et actions autonomes sur Jira ou production.

## Prérequis
T15 ; approuver modèle, limites de contexte et règle de refus.

## Livrables
Cas d'utilisation, adaptateur GenAI, contrat API et tests avec modèle simulé.

## Critères d'acceptation
- [x] Une réponse exploitable cite uniquement des sources présentes dans le contexte autorisé.
- [x] Un contexte vide ou insuffisant produit un refus explicite sans réponse inventée.
- [x] Une erreur ou expiration du fournisseur est remontée sans exposer de secrets ; aucun outil externe n'est exécuté.

## Validation

Sous Java 21.0.6 :

- `.\mvnw.cmd -pl core-service -am '-Dtest=AnswerQuestionUseCaseTest,GeminiTextGenerationAdapterTest,AnswerQuestionControllerTest,RagGenerationConfigurationTest,GeminiSpringAiConfigurationTest,LogReadSecurityTest,ArchitectureTest' '-Dsurefire.failIfNoSpecifiedTests=false' test --batch-mode --no-transfer-progress` : succès, 31 tests, 0 échec, 0 erreur, 0 ignoré.
- `.\mvnw.cmd -pl core-service -am test --batch-mode --no-transfer-progress` : succès, 251 tests, 0 échec, 0 erreur, 22 ignorés. Les tests optionnels Gemini, Ollama, pgvector et PostgreSQL/Jira n'ont pas été activés.
- `.\mvnw.cmd -P rag-generation -pl core-service -am test-compile --batch-mode --no-transfer-progress` : succès.
- `git diff --check` : succès.

Aucune clé Gemini ni base pgvector n'est utilisée ; les tests T16 sont
déterministes. La qualité sémantique des réponses et des refus reste à mesurer
en T17 ; l'activation réelle exige le profil opt-in et un compte dont
l'éligibilité gratuite et les conditions ont été vérifiées.
