---
name: pull-request-review
description: Auditer une pull request sans modifier le code, classer les constats et publier la revue.
argument-hint: "[numéro ou URL de PR]"
disable-model-invocation: true
user-invocable: true
---

# Revue de pull request

Appliquer `.github/agents/reviewer.agent.md`, `AGENTS.md` et le plan. Identifier
la PR et sa base réelle, puis examiner le diff, l'état Git et les changements
non commités pertinents sans les attribuer à tort à la PR.

1. Contrôler Clean Architecture, DDD, SOLID, périmètre atomique, sécurité,
   tests et critères du plan concernés.
2. Exécuter uniquement les vérifications ciblées non destructives disponibles.
3. Classer les constats par sévérité avec fichier, ligne, scénario, impact et
   preuve. Distinguer faits, risques et contrôles non réalisés.
4. Ne modifier ni fichier, index, historique, ni configuration. Publier le
   rapport sur la PR avec `gh pr comment` uniquement si la PR et les droits sont
   disponibles.
5. Rapporter les commandes, résultats et limites ; ne jamais présenter un test
   non exécuté comme réussi ni exposer de secret.
