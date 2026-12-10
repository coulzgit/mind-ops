# Persistance PostgreSQL

T09 conserve les événements de log, leurs analyses et les propositions de ticket
dans PostgreSQL. Les ports applicatifs restent indépendants de JPA :

- `LogEventRepositoryPort`
- `LogAnalysisRepositoryPort`
- `IncidentTicketProposalRepositoryPort`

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
- `log_ticket_proposals` ;
- `log_ticket_proposal_evidence`.

Toutes les tables du module utilisent le préfixe `log_` pour rendre leur
propriété explicite et éviter de mélanger leurs noms avec ceux d'autres modules.
Les longueurs des colonnes textuelles et des enums sont déclarées dans les
entités JPA en cohérence avec la migration.

La migration `log-service/src/main/resources/db/migration/V3__ticket_publications.sql`
crée `log_ticket_publications`, qui conserve les réservations de publication
par fournisseur, destination et événement pour les adaptateurs de tickets.

Une contrainte unique empêche deux propositions pour le même événement.

## Configuration

Flyway est désactivé pour les profils H2 locaux et les tests. Il est activé dans
`application-prod.yaml` avec `MINDOPS_FLYWAY_USERNAME` et
`MINDOPS_FLYWAY_PASSWORD`, distincts des identifiants runtime
`MINDOPS_DB_USERNAME` et `MINDOPS_DB_PASSWORD`, sur la même URL de base
`MINDOPS_DB_URL`. Le rôle runtime reçoit les privilèges de données nécessaires ;
les privilèges DDL sont réservés au rôle Flyway. Toutes les valeurs restent
externes et ne sont pas committées.

L'index RAG utilise une connexion PostgreSQL distincte, configurée par les
propriétés `mindops.rag.indexing.database.*` et désactivée tant que
`mindops.rag.indexing.enabled` est faux. Ses migrations résident sous
`db/rag-migration` et sont exécutées avec son propre rôle Flyway ; elles ne
s'appliquent pas à la datasource LogService. Les deux bases PostgreSQL
existantes restent configurées indépendamment.

## Tests PostgreSQL

Le test `PostgresPersistenceIntegrationTest` exécute les migrations et écritures
sur PostgreSQL 16. La CI fournit un service PostgreSQL dédié. En local,
`docker-compose.yml` démarre PostgreSQL pour l'application avec des rôles runtime
et Flyway séparés ; le README documente son démarrage et l'exécution de
`core-service`. Les tests d'intégration locaux utilisent les variables
`MINDOPS_TEST_POSTGRES_*` et nécessitent une base de test distincte.
