# T16 — Générer une réponse RAG avec citations

## Objectif
Exposer une réponse basée sur le contexte autorisé, ou un refus explicite.

## Inclus
Port de modèle, orchestration Spring AI selon T12, API de question, citations, limites et traitement des erreurs.

## Exclus
Interface Vue et actions autonomes sur Jira ou production.

## Prérequis
T15 ; approuver modèle, limites de contexte et règle de refus.

## Livrables
Cas d'utilisation, adaptateur GenAI, contrat API et tests avec modèle simulé.

## Critères d'acceptation
- [ ] Une réponse exploitable cite uniquement des sources présentes dans le contexte autorisé.
- [ ] Un contexte vide ou insuffisant produit un refus explicite sans réponse inventée.
- [ ] Une erreur ou expiration du fournisseur est remontée sans exposer de secrets ; aucun outil externe n'est exécuté.
