---
mode: agent
description: Récupère les commentaires de revue ligne par ligne d'une PR, applique les corrections et pousse sur la branche.
---

Récupère les commentaires de revue ligne par ligne de la Pull Request courante (ou de la PR ${input:prNumber} si fournie) :

```bash
REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
PR_NUM="${input:prNumber:-$(gh pr view --json number -q .number)}"
gh api "repos/$REPO/pulls/$PR_NUM/comments" --jq '.[] | {id: .id, fichier: .path, ligne: (.line // .original_line), auteur: .user.login, commentaire: .body}'
```
