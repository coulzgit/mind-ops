---
name: pull-request-testing
description: Compléter les tests ciblés d'une pull request, les exécuter, valider le diff puis pousser les corrections.
argument-hint: "[numéro, URL de PR ou périmètre de tests]"
disable-model-invocation: true
user-invocable: true
---

# Tests d'une pull request

Appliquer `.github/agents/tester.agent.md`, `AGENTS.md` et le plan. Vérifier la
branche, sa base, l'état du dépôt et les changements préexistants.

1. Identifier le comportement touché et les tests existants avant d'ajouter une
   dépendance ou un nouvel outil.
2. Compléter les tests métier, limites, erreurs, architecture et intégrations
   concernés avec des données synthétiques et des doubles appropriés.
3. Exécuter sous Java 21 les vérifications ciblées, puis la suite utile à la
   décision. Rapporter chaque commande, résultat, test ignoré et limite.
4. Examiner le diff, indexer uniquement les fichiers de la tâche et committer
   avec Conventional Commit, auteur Mind Ops et trailer requis.
5. Pousser uniquement sur la branche source validée ; ne jamais merger. Si
   aucune correction n'est nécessaire, ne pas créer de commit vide.
