---
name: deployment-readiness
description: Examiner les prérequis de déploiement, Compose, sauvegardes et sécurité avant une tâche de mise en service.
argument-hint: "[environnement, service ou cible de déploiement]"
disable-model-invocation: true
user-invocable: true
---

# Préparation du déploiement

Utiliser pour une tâche validée de déploiement ou d'exploitation. Lire le
plan et les fiches concernées T23 à T28, le `README.md`, Compose et les
runbooks existants ; distinguer la cible des composants effectivement prêts.

1. Identifier l'environnement, les services, versions, ports, dépendances,
   health checks et configurations, sans exposer de secrets. Vérifier
   isolation, moindre privilège, TLS, CORS, timeouts et observabilité selon le
   périmètre demandé.
2. Inspecter migrations, volumes, sauvegardes et restauration ; ne jamais
   supprimer, recréer ou écraser des données ou un volume existant sans
   autorisation explicite. Tester les procédures uniquement sur des ressources
   isolées approuvées, sans données de production.
3. Vérifier les commandes et tests disponibles, notamment la disponibilité
   des services et les contrôles ciblés non destructifs. Ne pas déployer,
   appeler Render ou modifier une infrastructure distante sans autorisation.
4. Documenter versions, commandes, résultats, contrôles non réalisés et
   prérequis manquants. Un build réussi ou un Compose présent ne prouve pas
   que la production est prête ; ne pas déclarer une phase terminée sans
   validation des critères et approbations applicables.
