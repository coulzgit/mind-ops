# T01 — Stabiliser le réacteur Maven

## Objectif
Obtenir une construction multi-module reproductible sous Java 21.

## Inclus
Aligner les coordonnées parent/enfants, packaging et modules ; vérifier wrapper, plugins et compilation des modules existants.

## Exclus
Fonctionnalités métier, profils et migration PostgreSQL.

## Prérequis
Aucun ; inspecter les POM et le wrapper existants.

## Livrables
POM et wrapper corrigés, commandes et prérequis de build documentés.

## Critères d'acceptation
- [ ] Avec JDK 21, `mvnw.cmd validate` puis `mvnw.cmd test` réussissent à la racine ; les équivalents Unix sont documentés.
- [ ] Le réacteur inclut les modules existants et aucun parent Maven local n'est introuvable.
- [ ] Compatibilité des dépendances dans le pom.xml vérifiée.
- [ ] Les échecs ou prérequis d'environnement éventuels sont explicitement rapportés.
