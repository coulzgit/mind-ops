# T07 — Préparer un ticket d'incident

## Objectif
Créer une proposition de ticket à partir d'une analyse, indépendamment de Jira.

## Inclus
Modèle de proposition, cas d'utilisation et port de publication ; résumé, preuve, sévérité, recommandation et statut.

## Exclus
Client Jira, transitions de workflow et validation humaine interactive.

## Prérequis
T06 ; préciser les conditions de création et de déduplication avant implémentation.

## Livrables
Modèle et cas d'utilisation testés avec un double du port.

## Critères d'acceptation
- [ ] Les tests vérifient les champs obligatoires, la traçabilité et les conditions de création approuvées.
- [ ] Une erreur de publication est visible ; aucun succès n'est simulé.
- [ ] Aucune transition sensible ni action de production n'est exécutée par le domaine.
