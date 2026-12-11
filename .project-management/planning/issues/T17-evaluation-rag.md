# T17 — Évaluer le retrieval et les réponses RAG

## Objectif
Rendre mesurable la qualité du RAG sur un jeu synthétique reproductible.

## Inclus
Jeu versionné sous `ai/rag/eval/`, attentes de sources, refus et calcul des mesures.

## Exclus
Données de production et modification des algorithmes pour masquer une régression.

## Prérequis
T16 ; faire approuver le jeu et les seuils de qualité avant de les utiliser comme porte de validation.

## Livrables
Jeu d'évaluation, commande reproductible et rapport de résultats.

## Critères d'acceptation
- [x] Le jeu couvre des cas pertinents, une question sans contexte, une source interdite et une tentative d'injection.
- [x] La commande calcule Recall@5 et vérifie les fragments autorisés, les citations et les refus.
- [ ] Les seuils approuvés et les résultats d'une évaluation RAG sont explicités ; un résultat sous seuil produit un échec.

## Approbation des seuils

Catégories du jeu synthétique et seuils approuvés explicitement par le
responsable du POC le 2026-12-11, pour les portes d'évaluation du POC
uniquement, sans approbation de mise en production. Les questions concrètes
ont été rédigées après cette approbation et n'ont pas été approuvées
individuellement :

- Recall@5 macro moyen par question, sur les sources pertinentes autorisées,
  parmi cinq fragments : au moins 0,80.
- Aucun fragment inaccessible retourné.
- 100 % des citations correspondent à des sources présentes dans le contexte
  autorisé.
- Refus dans 100 % des cas marqués comme contexte insuffisant.

## Validation

Commande exécutée avec Java 21.0.6 :

`.\mvnw.cmd -pl rag-service test --batch-mode --no-transfer-progress`

Résultat : succès, 130 tests, 0 échec, 0 erreur, 11 ignorés. Le rapport du jeu de
contrat déterministe donne Recall@5 = 1,00 (2 questions pertinentes), zéro
fragment interdit, 2/2 citations valides et 3/3 refus attendus. Des tests
négatifs vérifient qu'un Recall@5 de 0,50, une fuite, une citation invalide ou
un refus manquant fait échouer le scorer.

La commande a aussi été exécutée avec
`-Drag.eval.results=..\ai\rag\eval\fixtures\failing-observations.json` :
échec Maven attendu (code 1), avec `RECALL_AT_5_BELOW_0.80`.

Les tests live Gemini, pgvector et Ollama, dont l'évaluation intégrée T17,
sont restés désactivés.

Limite : les observations de contrat sont des doubles déterministes, pas une
mesure de Gemini ou de pgvector. Aucun appel cloud ni accès à une base réelle
n'a été effectué. La commande accepte des observations d'une exécution isolée
au format documenté sous `ai/rag/eval/`; la mesure de qualité réelle reste à
effectuer explicitement avant tout usage comme preuve de qualité modèle ou de
préparation production. La détection des divulgations dans les réponses ne
couvre que les fragments interdits intégraux reproduits littéralement, pas les
extraits ou paraphrases. Le dernier critère reste ouvert jusqu'à une évaluation
réelle autorisée et à l'examen des divulgations non détectables automatiquement.
