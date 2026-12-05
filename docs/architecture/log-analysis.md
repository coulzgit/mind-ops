# Analyse déterministe des événements de log

Le module `AnalyzeLogUseCase` orchestre l'analyse d'un `LogEvent`. Il dépend du
port `LogClassifierPort`, qui reste indépendant du fournisseur de classification.

## Contrat

`LogClassifierPort.classify(LogEvent)` retourne un `LogAnalysis` contenant :

- l'identifiant du log source ;
- son niveau ;
- une famille d'incident ;
- une criticité.

Une erreur du port est propagée par `AnalyzeLogUseCase` sous forme
`LogClassificationException`. L'analyse ne déclenche ni ticket, ni Jira, ni
action sur la production.

## Règles déterministes initiales

Les termes sont configurés sous `mindops.log-analysis.rules` dans
`log-service/src/main/resources/application.yaml`. Ils peuvent être remplacés
sans recompilation via une variable d'environnement ou une configuration
externe Spring. Utiliser une syntaxe de propriétés liée au profil disponible
en production, par exemple :

```text
MINDOPS_LOG_ANALYSIS_RULES_APPLICATION_0="..."
MINDOPS_LOG_ANALYSIS_RULES_APPLICATION_1="..."
```

Les variables peuvent être fournies séparément sans modifier ni rebuilder
l'application, par exemple :

```text
MINDOPS_LOG_ANALYSIS_RULES_SECURITY=unauthorized,forbidden,authentication,access-denied
MINDOPS_LOG_ANALYSIS_RULES_DATABASE=sql,jdbc,database,postgres,h2
```

La priorité est configurable sous `mindops.log-analysis.priority`. Les familles
sont évaluées dans cet ordre avant les familles restantes. La criticité est
configurable sous `mindops.log-analysis.severities` par niveau `LogLevel`.

Le processus doit être redémarré pour charger la nouvelle configuration externe.
La modification ne nécessite ni rebuild Maven ni nouvelle livraison de l'image
applicative : les mots-clés peuvent être injectés via le runtime/configuration
et le service redémarré avec eux. Les termes doivent être validés avant injection
en production pour éviter des règles trop larges.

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
