# T14 — Indexer les fragments et embeddings

## Objectif
Enregistrer les fragments et leurs vecteurs via les ports RAG.

## Inclus
Port et adaptateurs d'embeddings et de stockage retenus en T12 ; mises à jour et provenance.

## Exclus
Réponses générées, recherche utilisateur et fournisseurs non retenus.

## Prérequis
T12 et T13 ; modèles et paramètres doivent être approuvés.

## Livrables
Indexeur, migrations ou configuration nécessaires et tests isolés.

## Critères d'acceptation
- [x] Un fragment indexé est retrouvé avec sa provenance, version et droits via un test d'intégration isolé.
- [x] Une réindexation d'une même version n'introduit pas de doublon.
- [x] Les erreurs d'embedding et de stockage sont visibles et testées sans clé réelle.

## Vérification et approbation

Les trois critères sont approuvés pour le périmètre de tests isolés synthétiques :

- Prérequis : T12 est approuvée pour le POC synthétique ; les critères T13 sont vérifiés dans sa fiche.
- `.\mvnw.cmd -pl rag-service '-Dtest=PgVectorFragmentIndexAdapterIntegrationTest,PgvectorLocalIntegrationTest,PgvectorComposeIntegrationTest' test --batch-mode --no-transfer-progress` : succès, 5 tests, 0 échec, 0 erreur, 0 ignoré, sur le service local dédié PostgreSQL 16 / pgvector 0.8.1. Le test T14 contrôle la relecture des métadonnées, de la provenance, de la version et des rôles, puis vérifie qu'un double upsert ne crée qu'une ligne.
- `.\mvnw.cmd -pl rag-service -am '-Dtest=IndexFragmentsUseCaseTest,IngestAndIndexDocumentUseCaseTest,PgVectorFragmentIndexAdapterTest,GeminiEmbeddingAdapterTest' '-Dsurefire.failIfNoSpecifiedTests=false' test --batch-mode --no-transfer-progress` avec Java 21.0.6 : succès, 10 tests, 0 échec, 0 erreur, 0 ignoré. Les doubles couvrent les erreurs d'embedding et de stockage sans clé réelle.

Limite importante : l'intégration T14 utilise une table temporaire créée par le rôle de test ; elle ne valide pas l'application de V4 ni les droits du rôle runtime distinct sur la table persistante. La revue de PR #46 a relevé que V4 n'accorde pas explicitement ces droits et que la garde de séparation des bases peut être contournée par des alias d'URL. Les critères ci-dessus attestent donc le comportement de l'indexeur et de son adaptateur en isolation, mais n'approuvent pas l'utilisation opérationnelle de la migration et des rôles séparés. Aucune migration réelle contre la base LogService ou la base RAG runtime ni aucun appel Gemini n'a été exécuté.
