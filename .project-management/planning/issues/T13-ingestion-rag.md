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
- [x] Un document de test produit des fragments associés à sa source et à ses droits.
- [x] Un document invalide ou non autorisé est rejeté avec une erreur traçable.
- [x] Un test vérifie les limites de découpage configurées et l'absence de secrets dans les sorties.

## Validation
Critères vérifiés le 2026-12-10 dans `rag-service` (38 tests réussis, 0 échec) :
- Fragments, source et droits : `LocalIngestionTest` ingère les six exemples synthétiques (md, pdf, docx, xml, csv, yml) et vérifie la source et les rôles de chaque fragment, l'application des rôles approuvés par source et, dans `IngestDocumentTest`, la version, les dates et les positions.
- Rejets traçables : `IngestDocumentTest`, `LocalIngestionTest` et `RagIngestionConfigurationTest` couvrent les sources inconnues, l'accès refusé (rôle, environnement, service, identité absente), les documents vides, malformés, chiffrés, modifiés, trop volumineux ou de format inconnu, le XXE et le catalogue ambigu. Chaque rejet porte un motif stable (`UNKNOWN_SOURCE`, `ACCESS_DENIED`, `INVALID_DOCUMENT`, `LIMIT_EXCEEDED`, `SECRET_DETECTED`) et l'identifiant de la source, sans exposer le contenu ni les détails du fournisseur.
- Limites et secrets : `IngestDocumentTest` vérifie la limite approuvée de 1 000 caractères Unicode sans chevauchement (tailles 0 et 1 001 refusées, texte sans séparateur) ; `LocalIngestionTest`, la limite de 2 Mio ; `SecretDetectorLimitsTest` et `IngestDocumentTest`, le rejet des marqueurs de secrets approuvés sans divulguer leur valeur.

Limites : la taille des fragments est fixée par la politique approuvée dans `RagIngestionConfiguration`, sans propriété externe ; la traçabilité repose sur le motif et l'identifiant de l'exception, sans journal d'audit dédié ; la détection de secrets ne prétend pas être exhaustive.
