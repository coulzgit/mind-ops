---
mode: agent
description: Configure et vérifie PostgreSQL et pgvector localement pour le POC RAG.
---

Configure PostgreSQL et pgvector en local pour vérifier le socle RAG du POC
Mind Ops, conformément à `AGENTS.md`, au plan versionné et à l'ADR T12/T13.

## Contexte

- `docker-compose.yml` démarre déjà PostgreSQL 16 pour LogService, avec un
  volume persistant et des rôles distincts.
- `PgvectorLocalIntegrationTest` existe déjà. Il utilise une base locale
  dédiée, une table temporaire et des embeddings simulés de dimension 3.
- La dimension Gemini demandée de 768 reste à vérifier avec le service réel.
- T12 reste ouverte et T14 est bloquée jusqu'aux preuves et à l'approbation finale.

## Travail demandé

1. Inspecter le Compose actuel, ses scripts d'initialisation, les volumes, les
   tests et la documentation avant de choisir une solution.
2. Proposer puis implémenter une configuration pgvector locale simple, avec
   une base de test dédiée et des identifiants non sensibles configurables.
   Privilégier l'isolation des tests et préserver le fonctionnement existant
   de PostgreSQL et de LogService.
3. Choisir et documenter une image et une version compatibles ; vérifier que
   l'extension `vector` est disponible et activée dans la base de test.
4. Exécuter le test pgvector réel existant avec des données synthétiques.
   Documenter les commandes exactes, versions et résultats, y compris les
   échecs ou tests ignorés. Ne pas présenter le test en dimension 3 comme une
   validation de la dimension Gemini 768.
5. Mettre à jour la documentation directement concernée et consigner les
   preuves dans l'ADR, sans déclarer T12 ou T14 terminée.

## Contraintes

- Ne pas supprimer ni recréer un volume existant, ni écraser des données ou
  modifier une base existante sans mon autorisation explicite.
- Ne pas committer de secrets, utiliser de données réelles ou appeler Gemini.
- Ne pas implémenter l'indexation T14 ni anticiper la recherche RAG.
- Respecter le workflow Git du dépôt ; ne pas merger la PR.
- Si Docker ou la base de test est indisponible, signaler le blocage et ne
  pas prétendre que l'intégration réelle est validée.
