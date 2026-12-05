# Mind Ops - GenIA - RAG

Plateform IT - Monitoring Logs App.

**Stack :** Java 21 · Spring Boot 4 · Vue3 · Docker compose · Maven · H2 · Clean Architecture · DDD · Mockito

---

# 1. Démarrage rapide

## Prérequis

* JDK 21 ; `JAVA_HOME` doit pointer vers ce JDK (et non vers un JRE ou un autre JDK).
* Accès à Maven Central au premier lancement pour télécharger Maven 3.9.0 et les dépendances ; le Maven Wrapper est fourni.
* Docker Compose sera nécessaire pour l'environnement local lorsqu'il sera configuré.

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
