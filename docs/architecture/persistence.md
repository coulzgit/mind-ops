# Persistance PostgreSQL

T09 conserve les événements de log, leurs analyses et les propositions de ticket
dans PostgreSQL. Les ports applicatifs restent indépendants de JPA :

- `LogEventRepository`
- `LogAnalysisRepository`
- `IncidentTicketProposalRepository`

## Adaptateur

Les implémentations JPA sont dans
`log-service/src/main/java/com/logops/logservice/infrastructure/persistence`.
Le mapper convertit les types métier vers les entités JPA et inversement.
Les entités JPA restent en infrastructure.

## Schéma

La migration Flyway est
`log-service/src/main/resources/db/migration/V1__mindops_persistence.sql`.

Elle crée les tables :

- `log_events` ;
- `log_event_metadata` ;
- `log_analyses` ;
- `ticket_proposals` ;
- `ticket_proposal_evidence`.

Une contrainte unique empêche deux propositions pour le même événement.

## Configuration

Flyway est désactivé pour les profils H2 locaux et les tests. Il est activé dans
`application-prod.yaml`. Les variables `MINDOPS_DB_URL`,
`MINDOPS_DB_USERNAME` et `MINDOPS_DB_PASSWORD` restent externes et ne sont pas
committées.

## Tests PostgreSQL

Le test `PostgresPersistenceIntegrationTest` utilise Testcontainers avec
PostgreSQL 16. Docker doit être actif pour exécuter réellement les migrations
et les écritures. Sans Docker, le test est ignoré automatiquement.
