# AGENTS.md — Règles de Gouvernance & Workflow (Mind Ops)

## 1. Workflow Git & Pull Requests (STRICTEMENT OBLIGATOIRE)
- **INTERDICTION ABSOLUE** de créer des commits ou de pousser (`git push`) directement sur `master` ou `main`.
- **Isolation par tâche** : Avant toute création ou modification de fichier, exécute `git branch --show-current`.
    - Si tu es sur `master` ou `main`, crée immédiatement une branche dédiée depuis la dernière version à jour de `master` :
      `git checkout -b <type>/<yyyymmdd_nom-court-tache>`
    - Types autorisés : `feat/`, `fix/`, `tech/`, `docs/`, `release/`.
- **Atomicité** : Une branche = une seule tâche issue du plan (`.ia/planning/plan.md`). Ne mélange pas plusieurs fonctionnalités dans une même branche.
- **Soumission via PR** : Une fois la tâche terminée et les vérifications passées :
    1. Vérifie `git status` et `git diff --cached` avant chaque commit.
    2. Utilise le format **Conventional Commits** (`feat: ...`, `docs: ...`, `fix: ...`).
    3. Pousse la branche : `git push -u origin <branche>`.
    4. Ouvre une Pull Request via GitHub CLI (`gh pr create --fill`) ou indique clairement à l'utilisateur que la branche est prête pour revue.
- **INTERDICTION DE MERGE** : Tu n'as jamais l'autorisation de merger une PR dans `master` ou , `main`. Seule une validation humaine déclenche le merge.

## 2. Rôles des Agents
- **Agent Planner** : Rédige et met à jour uniquement les fichiers sous `.ia/planning/` dans une branche `docs/...`. Ne modifie pas le code applicatif.
- **Agent Implementer / Developper / Coder** : Implémente une tâche validée du plan dans sa propre branche `feat/...` ou `fix/...` ou `tech/...`.

## 3. Standards Techniques (RAG / GenAI)
- Ne jamais hardcoder de clés API, tokens ou chaînes de connexion (utiliser `.env` et vérifier `.gitignore`).
- Toute modification du pipeline RAG (chunking, embeddings, retrieval) doit inclure ou mettre à jour les tests unitaires/d'évaluation associés avant ouverture de la PR.
