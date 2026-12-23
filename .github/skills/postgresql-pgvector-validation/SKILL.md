---
name: postgresql-pgvector-validation
description: Préparer ou vérifier PostgreSQL et pgvector localement pour le POC RAG sans compromettre les données existantes.
argument-hint: "[service, test ou configuration pgvector]"
disable-model-invocation: true
user-invocable: true
---

# Validation locale PostgreSQL et pgvector

Utiliser pour une tâche approuvée de configuration ou de test pgvector. Lire
`AGENTS.md`, le plan, la fiche T12, l'ADR
`docs/architecture/modele-adr-decisions-rag-t12-t13.md`,
`docker-compose.yml` et `rag-service/README.md`.

1. Inspecter Compose, versions, volumes, bases, tests et configuration sans
   exposer d'identifiants. Préserver les services et données existants ; ne
   jamais supprimer ou recréer un volume, ni modifier une base existante sans
   autorisation explicite.
2. Utiliser uniquement une base locale de test dédiée, une extension `vector`
   vérifiée, des données synthétiques et des secrets fournis hors de Git. Si
   les conditions ne sont pas réunies, signaler le blocage.
3. Avec la base isolée autorisée, suivre `rag-service/README.md` pour les
   variables `MINDOPS_TEST_PGVECTOR_*` et le test `PgvectorLocalIntegrationTest`.
   Rapporter les versions, la commande exacte, les résultats et les tests
   ignorés ; un test ignoré ne valide pas l'intégration.
4. Choisir une image et une version compatibles, vérifier l'extension `vector`
   et documenter la configuration directement concernée. Ne pas implémenter
   l'indexation T14 ni anticiper la recherche RAG.
5. Ce test utilise des embeddings simulés de dimension 3 : il ne valide ni la
   dimension effective Gemini 768 ni l'indexation. Consulter T12 et l'ADR pour
   les preuves restantes et les approbations ; ne pas déclarer T12 ou T14
   achevée sans preuve et validation humaine.

Ne pas supprimer ni recréer un volume, utiliser de données réelles, committer
de secret ou appeler Gemini. Tout appel cloud distinct exige une autorisation,
la vérification de l'éligibilité du compte et le respect du budget approuvé.
