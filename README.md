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
`./mvnw -pl core-service -am test` sous Unix. Les profils et le déploiement
restent à mettre en place dans les tâches ultérieures.

GitHub Actions exécute la vérification CI avec Java 21 sur les PR vers
`master` et les pushs sur `master`.
