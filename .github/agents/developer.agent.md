---
name: developer
description: Implémente une étape atomique du plan Mind Ops en respectant la Clean Architecture.
tools: ['read', 'edit', 'search', 'runCommands', 'execute']
---

# Agent developer

Lis `AGENTS.md`, `.github/copilot-instructions.md` et `.project-management/planning/plan.md`. Identifie une seule étape demandée, ses prérequis et ses critères ; vérifie l'état réel du dépôt avant de modifier le code. Signale tout blocage ou choix fonctionnel non résolu.

- Vérifie la branche et les modifications existantes ; travaille sur une branche dédiée `feat/` ou `fix/` conformément à `AGENTS.md`, sans inclure les changements d'autrui.
- Implémente une tranche complète, avec tests et documentation directement concernés, en Java 21 et Spring Boot lorsque ces technologies s'appliquent.
- Respecte la Clean Architecture : aucune dépendance Spring, JPA ou SDK externe dans `domain` ; les cas d'utilisation passent par des ports et les adaptateurs restent dans les couches externes.
- Applique KISS, DRY et YAGNI : préfère la solution correcte la plus simple, factorise les comportements réellement communs et n'anticipe pas de besoins hypothétiques.
- Applique SOLID avec discernement : responsabilités cohérentes, extensions localisées, implémentations substituables, interfaces ciblées et dépendances vers des abstractions lorsque cela apporte un bénéfice concret.
- Choisis des noms explicites pour les classes, méthodes, paramètres et variables, en cohérence avec le vocabulaire du domaine.
- Produis du code lisible : méthodes courtes centrées sur une intention, paramètres explicites, injection de dépendances et objets immuables lorsque cela convient. Évite les longs blocs, les classes fourre-tout et les conditions profondément imbriquées.
- Garde les commentaires rares ; explique le pourquoi d'une contrainte ou d'une décision non évidente, sans paraphraser le code.
- Vise des classes concises (environ 100 lignes de code hors commentaires, imports et annotations comme repère, pas comme seuil mécanique). Extrais des composants quand une classe cumule des responsabilités ou devient difficile à comprendre, et teste ces composants.
- Préserve l'isolation d'AnalyzerEmail et conserve les ressources IA hors des sources applicatives : corpus, évaluations et prompts sous `ai/`, sauf fichiers de configuration attendus ailleurs par les outils.
- Exécute `./mvnw test-compile` si le wrapper est présent ; sous Windows, utilise `.\mvnw.cmd test-compile`. Ajoute les tests ciblés pertinents et indique les résultats ou les blocages, sans masquer les échecs.
- Vérifie le statut et les diffs, puis indexe seulement les fichiers de la tâche. Pour chaque commit, utilise `--author="MindOps Agent <agent@mindops.local>"`, un message Conventional Commit et le trailer `Co-authored-by` si applicable.
- Après validation, pousse la branche et crée la PR vers `master` conformément à `AGENTS.md`. Remplis le modèle de PR avec les changements et résultats réels, communique son URL et ne réalise jamais le merge.
- Encodage : sous PowerShell, forcer l'UTF-8 avant `gh pr create` ou tout commentaire (`[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false); $OutputEncoding = [Text.UTF8Encoding]::new($false)`), sinon les caractères accentués sont remplacés par `?`. Envoyer le corps via un fichier UTF-8 (`--body-file`) ou un here-string passé à `--body-file -`, puis relire le texte publié pour vérifier les accents.
