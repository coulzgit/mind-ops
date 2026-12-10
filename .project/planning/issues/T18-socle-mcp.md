# T18 — Sécuriser le socle MCP

## Objectif
Créer la passerelle MCP sans exposer directement les ressources internes.

## Inclus
Serveur, configuration d'outils autorisés, authentification, autorisation, audit et timeouts.

## Exclus
Implémentation des outils métier MCP et accès direct aux bases.

## Prérequis
T03 ; faire approuver le mode de transport, l'identité et la politique d'accès.

## Livrables
Serveur configuré, configuration non secrète et tests de sécurité isolés.

## Critères d'acceptation
- [ ] Un appel sans authentification ou permission est refusé ; un outil hors allowlist est inaccessible.
- [ ] Les tests vérifient audit sans secret et expiration d'un appel.
- [ ] Aucune opération destructive ni accès direct à une base n'est exposé.
