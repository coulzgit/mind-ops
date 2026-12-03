# T15 — Rechercher des fragments autorisés

## Objectif
Retourner un contexte pertinent respectant les droits du demandeur.

## Inclus
Port et cas d'utilisation de recherche, limite de résultats, filtrage des autorisations et provenance.

## Exclus
Génération de réponse et interface utilisateur.

## Prérequis
T14 ; faire approuver les règles d'autorisation et le nombre maximal de fragments.

## Livrables
Recherche testée avec exemples de droits et résultats.

## Critères d'acceptation
- [ ] Les tests couvrent source autorisée, source interdite et absence de résultat.
- [ ] Aucun fragment interdit n'est transmis dans le contexte retourné.
- [ ] Chaque résultat comporte une référence de source exploitable et respecte la limite configurée.
