# T26 — Réaliser la recette globale et les runbooks

## Objectif
Vérifier le parcours complet et documenter les opérations nécessaires.

## Inclus
Recette d'un log jusqu'au ticket simulé, recherche RAG avec citations, permissions MCP, interface et procédures de diagnostic.

## Exclus
Validation fictive de production, accès non autorisé aux services réels et implémentation email.

## Prérequis
T04, T17, T19, T21, T22 et T25 ; les prérequis transitifs incluent collecte, stockage et Jira.

## Livrables
Scénarios automatisés ou reproductibles, résultats et runbooks de diagnostic et restauration.

## Critères d'acceptation
- [ ] Un log synthétique est collecté, analysé, consulté et relié à un ticket Jira simulé.
- [ ] Une question RAG retourne des citations autorisées ; contexte insuffisant et accès refusé sont vérifiés.
- [ ] La recette vérifie les refus MCP et le parcours UI ; chaque commande et résultat est consigné.
- [ ] Tout contrôle non exécuté ou tout échec bloque la déclaration de conformité et figure dans le rapport.
