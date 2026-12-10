# T19 — Exposer les outils MCP autorisés

## Objectif
Rendre accessibles les cas d'utilisation utiles via le socle MCP.

## Inclus
Lecture de logs et tickets, création autorisée de ticket, recherche RAG et santé ; validation des entrées et permissions par outil.

## Exclus
Transitions sensibles Jira, accès direct au stockage et outils destructifs.

## Prérequis
T10, T11, T16 et T18 ; approuver l'allowlist, les permissions et la validation humaine éventuelle.

## Livrables
Adaptateurs d'outils MCP et tests de contrat.

## Critères d'acceptation
- [ ] Chaque outil autorisé appelle le cas d'utilisation correspondant avec des entrées validées.
- [ ] Les tests refusent les permissions insuffisantes et les entrées invalides.
- [ ] Aucun appel ne contourne les règles Jira ou ne déclenche une action de production.
