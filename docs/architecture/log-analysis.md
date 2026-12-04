# Analyse déterministe des événements de log

Le module `AnalyzeLogUseCase` orchestre l'analyse d'un `LogEvent`. Il dépend du
port `LogClassifier`, qui reste indépendant du fournisseur de classification.

## Contrat

`LogClassifier.classify(LogEvent)` retourne un `LogAnalysis` contenant :

- l'identifiant du log source ;
- son niveau ;
- une famille d'incident ;
- une criticité.

Une erreur du port est propagée par `AnalyzeLogUseCase` sous forme
`LogClassificationException`. L'analyse ne déclenche ni ticket, ni Jira, ni
action sur la production.

## Règles déterministes initiales

Les mots sont cherchés sans casse dans le message et la pile d'exécution :

| Famille | Termes initiaux |
|---|---|
| SECURITY | unauthorized, forbidden, authentication, access denied |
| TIMEOUT | timeout, timed out, deadline exceeded |
| CONNECTION | connection refused/reset, network, ConnectException |
| RESOURCE | out of memory, no space, disk, resource |
| DATABASE | SQL, JDBC, database, Postgres, H2, locked |
| APPLICATION | exception, error, failed, failure |
| UNKNOWN | aucune correspondance |

La criticité vient uniquement du niveau :

| Niveau | Criticité |
|---|---|
| FATAL | CRITICAL |
| ERROR | HIGH |
| WARN | MEDIUM |
| INFO, DEBUG, TRACE | LOW |

Ces règles sont explicites et reproductibles. Elles ne constituent pas une
classification IA. Toute modification substantielle devra être approuvée et
couverte par des tests avant implémentation.
