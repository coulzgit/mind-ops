# T14 — Indexer les fragments et embeddings

## Objectif
Enregistrer les fragments et leurs vecteurs via les ports RAG.

## Inclus
Port et adaptateurs d'embeddings et de stockage retenus en T12 ; mises à jour et provenance.

## Exclus
Réponses générées, recherche utilisateur et fournisseurs non retenus.

## Prérequis
T12 et T13 ; modèles et paramètres doivent être approuvés.

## Livrables
Indexeur, migrations ou configuration nécessaires et tests isolés.

## Critères d'acceptation
- [ ] Un fragment indexé est retrouvé avec sa provenance, version et droits via un test d'intégration isolé.
- [ ] Une réindexation d'une même version n'introduit pas de doublon.
- [ ] Les erreurs d'embedding et de stockage sont visibles et testées sans clé réelle.
