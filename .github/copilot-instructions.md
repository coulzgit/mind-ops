# Instructions GitHub Copilot & Agents VS Code

Lis et applique impérativement l'ensemble des règles définies dans `AGENTS.md` à la racine du dépôt avant toute action.

## Règles critiques pour les sessions autonomes (Agent Mode)
1. **Vérification de branche préalable** : Ta toute première commande terminal dans une nouvelle session doit être `git branch --show-current`. Si le résultat est `master` ou `main`, crée une nouvelle branche (`git checkout -b <type>/<tache>`) avant d'éditer le moindre fichier.
2. **Validation avant commit** : N'utilise jamais `git add .` à l'aveugle. Ajoute explicitement les fichiers ciblés (`git add -- <fichier>`) et inspecte le diff avant de commiter.
3. **Fin de tâche** : Ne considère jamais une tâche comme terminée tant que les changements ne sont pas poussés sur une branche distante dédiée prête pour une Pull Request.
