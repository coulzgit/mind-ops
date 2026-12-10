# T06 — Analyser et classifier un événement

## Objectif
Produire une analyse métier traçable à partir d'un log normalisé.

## Inclus
Cas d'utilisation, port de classification, niveau, famille et criticité ; règles déterministes initiales explicitement documentées.

## Exclus
Appel réel à un LLM, ticket Jira et actions sur la production.

## Prérequis
T05 ; faire valider les règles de classification avant leur implémentation.

## Livrables
Cas d'utilisation, contrat de résultat et tests unitaires.

## Critères d'acceptation
- [ ] Des exemples couvrent chaque règle de classification approuvée et le cas non classifiable.
- [ ] Le résultat référence l'événement d'origine et ne déclenche aucune action externe.
- [ ] Les erreurs du port sont propagées explicitement ; les tests n'utilisent ni Spring ni fournisseur réel.
