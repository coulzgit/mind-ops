# T10 — Exposer les logs et analyses par API

## Objectif
Permettre la consultation des événements, analyses et propositions de tickets.

## Inclus
API REST de lecture, DTO et validation, pagination, erreurs et contrat documenté.

## Exclus
Interface Vue, collecte, modification de statut Jira et API RAG.

## Prérequis
T07 et T09 ; définir la politique d'accès avant ouverture de l'API.

## Livrables
Contrat HTTP, contrôleurs et tests de présentation.

## Critères d'acceptation
- [ ] Les tests couvrent liste paginée, détail existant, identifiant inconnu et paramètres invalides.
- [ ] Les réponses exposent les données documentées sans entité JPA ni secret.
- [ ] Un accès non autorisé est refusé selon la politique approuvée.
