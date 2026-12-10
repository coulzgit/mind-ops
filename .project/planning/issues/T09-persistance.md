# T09 — Persister les logs et analyses dans PostgreSQL

## Objectif
Conserver et retrouver les événements, analyses et propositions de tickets.

## Inclus
Ports nécessaires, adaptateurs PostgreSQL, migrations versionnées et tests d'intégration pour les trois types de données.

## Exclus
Index vectoriel, interface utilisateur et création Jira.

## Prérequis
T02, T05, T06 et T07.

## Livrables
Schéma, migrations, adaptateurs et tests PostgreSQL isolés.

## Critères d'acceptation
- [ ] Une base vide applique les migrations et restitue un événement, son analyse et sa proposition de ticket avec leurs liens.
- [ ] Un test vérifie l'échec explicite d'une écriture invalide.
- [ ] Les tests d'intégration s'exécutent contre PostgreSQL et ne nécessitent pas de données réelles.
