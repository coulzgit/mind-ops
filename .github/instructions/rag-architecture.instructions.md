---
description: "Frontières Clean Architecture du module RAG"
applyTo: "rag-service/src/main/java/**/*.java"
---

# Architecture RAG

- Garder le domaine indépendant de Spring, JPA, JDBC, GenAI, pgvector et tout
  transport.
- Faire passer les cas d'utilisation par des ports applicatifs ; placer les
  adaptateurs et configurations dans `infrastructure`.
- Ne jamais importer les types internes d'un autre module fonctionnel.
- Ne placer dans `core-service` ni cas d'utilisation, DTO, contrôleur ni
  modèle RAG.
- Mapper modèles et erreurs aux frontières ; ne pas propager directement des
  types fournisseur dans l'application.
