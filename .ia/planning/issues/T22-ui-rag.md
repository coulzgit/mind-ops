# T22 — Interroger le RAG dans Vue

## Objectif
Permettre une question et afficher la réponse avec ses sources.

## Inclus
Formulaire, réponse, citations, refus et états d'erreur et de chargement.

## Exclus
Appel direct du fournisseur GenAI et actions de production.

## Prérequis
T16 et T20.

## Livrables
Écran de recherche et tests frontend avec API simulée.

## Critères d'acceptation
- [ ] Les tests affichent une réponse et les citations retournées par l'API.
- [ ] Un refus, une erreur et un état de chargement sont visibles.
- [ ] Aucun secret ni clé de fournisseur ne figure dans le code ou le bundle frontend.
