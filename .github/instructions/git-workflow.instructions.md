---
description: "Workflow Git des contributions Mind Ops"
applyTo: "**/*"
excludeAgent: "code-review"
---

# Workflow Git

- Vérifier branche et état avant modification ; créer une branche dédiée si la
  branche courante est `master` ou `main`.
- Préserver les changements préexistants et limiter la tâche à un périmètre
  atomique.
- Examiner le diff, puis indexer explicitement les fichiers concernés ; ne
  jamais utiliser `git add .` aveuglément.
- Commit avec Conventional Commit,
  `--author="MindOps Agent <agent@mindops.local>"` et le trailer Co-authored-by
  requis.
- Pousser une branche dédiée, utiliser le modèle de PR, documenter les
  vérifications réelles et ne jamais merger.
