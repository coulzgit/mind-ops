---
name: pull-request-security-review
description: Auditer la sécurité d'une pull request et publier un verdict PASS ou BLOCK motivé.
argument-hint: "[numéro ou URL de PR]"
disable-model-invocation: true
user-invocable: true
---

# Revue de sécurité d'une pull request

Appliquer `.github/agents/security.agent.md`, `AGENTS.md` et le plan. Examiner
la PR réelle, sa base et son diff sans modifier les fichiers, l'index ni
l'historique.

1. Rechercher secrets, données sensibles, validation des entrées,
   authentification, autorisations, dépendances et injection.
2. Examiner les ressources bornées, fuites mémoire, OOM, files, connexions,
   concurrence, interblocages, transactions, annulations et timeouts.
3. Distinguer vulnérabilité reproduite, risque conditionnel et contrôle non
   vérifié. Ne pas inventer de seuil ni lancer de test intrusif sur un système
   réel.
4. Documenter chaque constat par sévérité avec fichier, ligne, scénario, impact,
   preuve, correction et limite.
5. Publier avec `gh pr comment` un verdict `PASS` ou `BLOCK`. `BLOCK` exige un
   risque établi ou un contrôle indispensable non vérifiable ; ne pas confondre
   absence de preuve et vulnérabilité.
