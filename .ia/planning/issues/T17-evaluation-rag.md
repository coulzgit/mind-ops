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
- [ ] Le jeu couvre au moins un cas pertinent, un cas sans contexte et un accès interdit.
- [ ] La commande calcule les mesures de retrieval et vérifie citations et refus.
- [ ] Les seuils approuvés et les résultats sont explicités ; un résultat sous seuil produit un échec.
