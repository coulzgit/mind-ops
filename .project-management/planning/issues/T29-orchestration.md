# T29 — Relier collecte, analyse et ticket

Cette fiche concerne uniquement le workflow métier LogService. Elle ne
correspond pas a `orchestrator-service` ni a l'orchestration des agents
definie par ADR-001 ; voir les fiches T30-T35.

## Objectif
Faire circuler un événement collecté jusqu'à une proposition de ticket traçable.

## Inclus
Orchestration des ports existants, conservation des identifiants, gestion explicite des erreurs et politique de reprise validée.

## Exclus
Nouveaux connecteurs et modification automatique des statuts Jira.

## Prérequis
T08, T09 et T11 ; approuver les conditions de publication et de reprise après échec.

## Livrables
Composition des adaptateurs et test de parcours isolé avec Jira simulé.

## Critères d'acceptation
- [ ] Un log synthétique est normalisé, analysé, conservé et relié à un identifiant de ticket simulé.
- [ ] Les tests couvrent un échec de stockage et un échec Jira sans déclarer un succès.
- [ ] Une reprise respecte la politique de déduplication approuvée et ne déclenche aucune transition sensible.
