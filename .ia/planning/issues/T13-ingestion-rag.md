# T13 — Préparer les documents pour le RAG

## Objectif
Transformer les sources autorisées en fragments traçables prêts à indexer.

## Inclus
Lecture des sources approuvées, extraction, découpage et métadonnées de provenance, version, date et autorisations.

## Exclus
Création d'embeddings, recherche et génération.

## Prérequis
T12 ; faire approuver la liste des sources initiales et la politique de rédaction des données.

## Livrables
Pipeline d'ingestion, exemples synthétiques et tests de transformation.

## Critères d'acceptation
- [ ] Un document de test produit des fragments associés à sa source et à ses droits.
- [ ] Un document invalide ou non autorisé est rejeté avec une erreur traçable.
- [ ] Un test vérifie les limites de découpage configurées et l'absence de secrets dans les sorties.
