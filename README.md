# Mind Ops - GenIA - RAG

Plateform IT - Monitoring Logs App.

**Stack :** Java 21 · Spring Boot 4 · Vue3 · Docker compose · Maven · H2 · Clean Architecture · DDD · Mockito

---

# 1. Démarrage rapide

## Prérequis

* JDK 21 ; `JAVA_HOME` doit pointer vers ce JDK (et non vers un JRE ou un autre JDK).
* Accès à Maven Central au premier lancement pour télécharger Maven 3.9.0 et les dépendances ; le Maven Wrapper est fourni.
* Docker Desktop avec Docker Compose v2 pour lancer PostgreSQL en local.

Sous PowerShell, si `JAVA_HOME` pointe vers un autre JDK, le définir pour la
session courante avant d'utiliser le wrapper :

```powershell
$env:JAVA_HOME = "C:\chemin\vers\jdk-21"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

## Vérifier le build

Depuis la racine du dépôt :

| Vérification | Windows | Unix |
|---|---|---|
| Version de Java et Maven | `.\mvnw.cmd --version` | `./mvnw --version` |
| Validation du réacteur | `.\mvnw.cmd validate` | `./mvnw validate` |
| Tests des modules | `.\mvnw.cmd test` | `./mvnw test` |
| Construction des artefacts | `.\mvnw.cmd package` | `./mvnw package` |
| Vérification CI complète | `.\mvnw.cmd clean verify --batch-mode --no-transfer-progress` | `./mvnw clean verify --batch-mode --no-transfer-progress` |

Le réacteur construit `log-service` comme bibliothèque, puis `core-service`
comme application Spring Boot. Pour cibler le cœur et ses dépendances, utiliser
`.\mvnw.cmd -pl core-service -am test` sous Windows ou
`./mvnw -pl core-service -am test` sous Unix. Le déploiement reste à mettre
en place dans une tâche ultérieure.

GitHub Actions exécute la vérification CI avec Java 21 sur les PR vers
`master` et les pushs sur `master`.

Les frontières des couches et les tests ArchUnit sont décrits dans
[docs/architecture/frontieres.md](docs/architecture/frontieres.md).
La collaboration entre les modules fonctionnels et les contrats via ports y est
également définie.
La cible de plateforme d'agents, son orchestrateur et ses règles de
classification sont décidés dans
[ADR-001](docs/architecture/ADR-001%20%E2%80%94%20Plateforme%20d%E2%80%99%C3%A9quipe%20d%E2%80%99agents%20software%20engineering.md)
et séquencés dans le [plan versionné](.project-management/planning/plan.md).
Le point d'extension indépendant prévu pour AnalyzerEmail est décrit dans
[docs/architecture/analyzer-email.md](docs/architecture/analyzer-email.md).
Le modèle métier des événements normalisés est décrit dans
[docs/architecture/log-event.md](docs/architecture/log-event.md).
Le collecteur HTTP JSON de première source est décrit dans
[docs/architecture/log-collector.md](docs/architecture/log-collector.md).
La persistance PostgreSQL, les ports et les migrations sont décrits dans
[docs/architecture/persistence.md](docs/architecture/persistence.md).
La préparation indépendante d'une proposition de ticket est décrite dans
[docs/architecture/ticket-proposal.md](docs/architecture/ticket-proposal.md).
Les règles déterministes d'analyse sont décrites dans
[docs/architecture/log-analysis.md](docs/architecture/log-analysis.md).

## Profils

Activer un profil Spring avec `SPRING_PROFILES_ACTIVE=dev`, `test` ou `prod`.
`dev` et `test` utilisent des bases H2 en mémoire distinctes ; le profil `test`
crée une base isolée pour chaque contexte. Le profil par défaut reste inchangé.
Le profil `prod` refuse de démarrer s'il est combiné avec `dev` ou `test`.

Le profil `prod` exige les variables `MINDOPS_DB_URL`, `MINDOPS_DB_USERNAME`,
`MINDOPS_DB_PASSWORD`, `MINDOPS_FLYWAY_USERNAME` et `MINDOPS_FLYWAY_PASSWORD`
non vides. L'application utilise les identifiants `MINDOPS_DB_*` pour ses
opérations courantes ; Flyway utilise la même URL de base et un compte
`MINDOPS_FLYWAY_*` distinct pour exécuter les migrations. Accorder au compte
applicatif uniquement les droits runtime nécessaires, et réserver les
privilèges DDL au compte Flyway.
Fournir les secrets par le mécanisme de l'environnement, jamais dans Git.
Exemple de forme non sensible : URL `jdbc:h2:mem:exemple`, utilisateur
`utilisateur-exemple`, mot de passe `mot-de-passe-exemple` ; cet exemple H2 ne
constitue pas une configuration de production.

Le profil **Maven** `int` est distinct des profils Spring : il exécute les
tests `*IT` via Failsafe pendant `verify`. Depuis la racine :

```powershell
.\mvnw.cmd -Pint verify
```

Sous Unix : `./mvnw -Pint verify`. Un simple `test` n'exécute pas Failsafe.

## Documentation des API

Avec le profil Spring `dev`, Swagger UI est disponible à
`http://localhost:8080/swagger-ui/index.html` et le document OpenAPI JSON à
`http://localhost:8080/v3/api-docs` (adapter le port si nécessaire). La
documentation décrit les API exposées par `core-service`, notamment
`POST /api/logs/collect`.

Swagger est désactivé par défaut avec les autres profils. Pour l'activer
explicitement en local, notamment avec le profil `prod` utilisé avec Docker,
définir `MINDOPS_API_DOCS_ENABLED=true` avant de lancer l'application. Définir
la variable à `false` permet également de le désactiver avec `dev`.
Ces endpoints ne sont pas authentifiés et Swagger UI permet d'envoyer des
requêtes : ne les activer que dans un environnement de confiance, ou après
mise en place de contrôles d'accès adaptés.

## API de lecture des logs

Les routes de lecture exigent un JWT ou une clé interne, avec un périmètre
d'accès. Cette configuration ne protège pas la collecte existante `POST /api/logs/collect`,
ni les autres endpoints ; elle ne constitue pas une sécurité générale de
l'application.

Pour les JWT, configurer `MINDOPS_JWT_ISSUER`, `MINDOPS_JWT_AUDIENCE` et
`MINDOPS_JWT_JWK_SET_URI` vers les clés du fournisseur de confiance. L'URL
JWKS doit utiliser HTTPS ; les redirections ne sont pas suivies. La
signature, l'émetteur, l'audience, le sujet et l'expiration sont vérifiés ;
`roles`, `environments` et `services` doivent être des tableaux de chaînes.
Les rôles de lecture sont `MINDOPS_VIEWER`, `MINDOPS_OPERATOR` et
`MINDOPS_ADMIN`.

Pour les services internes, fournir `MINDOPS_INTERNAL_API_KEY` dans
`X-Internal-Api-Key`, et configurer `MINDOPS_INTERNAL_ENVIRONMENTS` et
`MINDOPS_INTERNAL_SERVICES` comme listes séparées par des virgules sans espaces.
La clé possède l'identité `INTERNAL_SERVICE`, distincte des utilisateurs.
L'absence de configuration refuse l'accès ; ne jamais versionner de clé réelle.
Un JWT et une clé fournis ensemble sont refusés.

Les périmètres exigent l'environnement **et** le service ; `*` ne donne
accès à toutes les valeurs d'une dimension que s'il est explicitement
configuré. Le filtrage est effectué avant pagination et calcul du total,
ainsi que pour chaque détail. Aucun rôle ne donne un accès global implicite.

- `GET /api/logs?page=0&size=20` retourne `items`, `page`, `size` et
  `totalElements`. La page commence à zéro ; la taille est comprise entre 1 et
  100, avec un décalage maximal de 2 147 483 647. Tri par date décroissante
  puis identifiant croissant. Les index de lecture sont installés par la
  migration Flyway V2 ; les décalages élevés et le calcul du total restent
  coûteux sur de grands volumes. Prévoir des limites de débit et des timeouts
  au déploiement, et mesurer les plans et la charge avant exposition.
- `GET /api/logs/{id}` retourne `event`, `analysis` et `proposal` ; ces deux
  derniers champs sont `null` en l'absence de données associées.

Les événements ne contiennent que `id`, `occurredAt` et `level`. L'analyse
contient `level`, `family` et `severity` ; la proposition contient `id`,
`createdAt`, `family`, `severity` et `status`. Les champs libres, métadonnées,
identifiants de corrélation, source, environnement et service ne sont pas
exposés. Les paramètres ou UUID invalides retournent 400, une authentification
absente ou invalide 401, un accès sans permission 403, et un détail inconnu ou
hors périmètre 404. Exiger TLS pour les appels clients afin de protéger les
JWT et clés internes en transit.

## Lancer l'application en local avec Docker Desktop

`docker-compose.yml` démarre PostgreSQL 16 et crée deux rôles séparés : un rôle
runtime pour l'application et un rôle de migration Flyway. Le port est limité à
`127.0.0.1`. Depuis PowerShell, à la racine du dépôt :

```powershell
$env:MINDOPS_DB_URL = "jdbc:postgresql://localhost:5434/mindops"
$env:MINDOPS_DB_USERNAME = "mindops_app"
$env:MINDOPS_DB_PASSWORD = "mindops-app-local"
$env:MINDOPS_FLYWAY_USERNAME = "mindops_migrator"
$env:MINDOPS_FLYWAY_PASSWORD = "mindops-migrator-local"
$env:MINDOPS_TEST_POSTGRES_URL = "jdbc:postgresql://localhost:5434/mindops_test"
$env:MINDOPS_TEST_POSTGRES_USERNAME = "mindops_app"
$env:MINDOPS_TEST_POSTGRES_PASSWORD = "mindops-app-local"
$env:MINDOPS_TEST_POSTGRES_FLYWAY_USERNAME = "mindops_migrator"
$env:MINDOPS_TEST_POSTGRES_FLYWAY_PASSWORD = "mindops-migrator-local"
$env:SPRING_PROFILES_ACTIVE = "prod"
docker compose up -d --wait
.\mvnw.cmd -pl core-service -am install
.\mvnw.cmd -pl core-service spring-boot:run
```

La première commande Maven installe les modules du réacteur dans le dépôt Maven
local ; la seconde cible le module `core-service` pour lancer l'application,
connectée à PostgreSQL dans Docker. Le profil `prod` est utilisé ici uniquement
pour activer PostgreSQL et Flyway ; les valeurs par défaut Compose sont réservées
à un environnement local et ne doivent jamais être réutilisées en production.
Lancer ensuite les tests PostgreSQL avec :

```powershell
.\mvnw.cmd -pl log-service -Dtest=PostgresPersistenceIntegrationTest test
```

Le service crée une base `mindops_test` distincte avec les mêmes rôles à moindre
privilège. Le volume nommé conserve les deux bases après l'arrêt des conteneurs.
Pour arrêter PostgreSQL sans supprimer les données :

```powershell
docker compose down
```

Pour arrêter la base et supprimer ses données locales :

```powershell
docker compose down -v
```

Le port hôte par défaut est `5434`. La variable `MINDOPS_DB_PORT` permet de
choisir un autre port ; adapter alors les URL JDBC ci-dessus. Les variables
`MINDOPS_POSTGRES_ADMIN_PASSWORD`, `MINDOPS_DB_USERNAME`,
`MINDOPS_DB_PASSWORD`, `MINDOPS_FLYWAY_USERNAME` et
`MINDOPS_FLYWAY_PASSWORD` permettent de personnaliser les identifiants locaux.
Les rôles ne sont créés qu'à l'initialisation du volume ; après un changement
d'identifiants, supprimer ce volume avec `docker compose down -v` avant de
redémarrer.

Pour les tests RAG, un service pgvector isolé et activé à la demande est défini
dans le même fichier Compose. Sa configuration et sa procédure de test sont
décrites dans [rag-service/README.md](rag-service/README.md#base-pgvector-locale-isolée).
