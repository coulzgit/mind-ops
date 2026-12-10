# T13 — Préparer les documents pour le RAG

## Objectif
Transformer les sources autorisées en fragments traçables prêts à indexer.

## Inclus
Lecture des sources approuvées, extraction, découpage et métadonnées de provenance, version, date et autorisations.

## Exclus
Création d'embeddings, recherche et génération.

## Prérequis
T12 approuvée provisoirement ; liste des sources initiales et politique de rédaction des données approuvées. Dérogation approuvée le 2026-12-09 : T13 peut commencer sans attendre la clôture définitive de T12.

## Vérifications techniques pendant T13
En parallèle du pipeline, prévoir des essais isolés sur des données strictement synthétiques avec Gemini et une base pgvector locale dédiée, conformément à l'[ADR](../../../docs/architecture/modele-adr-decisions-rag-t12-t13.md). Le budget cloud est de 0 € : aucun appel réel avant vérification de l'éligibilité à l'offre gratuite et des conditions applicables au compte. Consigner les versions, la dimension effective des embeddings et sa compatibilité avec pgvector, ainsi qu'un essai de génération. Ces essais ne font pas partie du pipeline d'ingestion : aucun embedding, recherche ou génération n'est ajouté à celui-ci. Les résultats restent à examiner et à approuver avant la clôture de T12 ; en cas d'échec ou d'absence de preuve, T12 reste ouverte et les tâches qui exigent sa clôture, notamment T14, restent bloquées.

## Livrables
Pipeline d'ingestion, exemples synthétiques et tests de transformation.

## Critères d'acceptation
- [ ] Un document de test produit des fragments associés à sa source et à ses droits.
- [ ] Un document invalide ou non autorisé est rejeté avec une erreur traçable.
- [ ] Un test vérifie les limites de découpage configurées et l'absence de secrets dans les sorties.
