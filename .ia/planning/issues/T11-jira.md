# T11 — Publier une proposition dans Jira

## Objectif
Implémenter le port de publication de ticket via un adaptateur Jira.

## Inclus
Mapping du projet et des champs, configuration externe, timeout, erreurs et déduplication selon la politique validée.

## Exclus
Transitions sensibles automatiques, secrets versionnés et appels réels en tests.

## Prérequis
T07 ; faire confirmer instance Jira, projet, type de ticket, champs, authentification et politique de création.

## Livrables
Adaptateur, exemples non secrets, documentation de mapping et tests contractuels.

## Critères d'acceptation
- [ ] Un serveur simulé reçoit les champs validés et renvoie un identifiant conservé pour la traçabilité.
- [ ] Les tests couvrent réponse d'erreur, timeout et répétition selon la politique de déduplication.
- [ ] Aucun secret n'apparaît dans les logs ; aucune transition sensible n'est effectuée.
