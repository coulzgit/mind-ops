# T27 — Préparer sauvegarde et rétention

## Objectif
Pouvoir restaurer les données PostgreSQL selon une politique approuvée.

## Inclus
Procédures de sauvegarde, restauration et rétention, avec exercice sur une base isolée.

## Exclus
Sauvegarde de production non autorisée et définition arbitraire des durées.

## Prérequis
T23 ; faire approuver durées de rétention, fréquence et objectifs de restauration.

## Livrables
Procédures, configuration non secrète et résultat d'un exercice de restauration.

## Critères d'acceptation
- [ ] Un jeu synthétique sauvegardé est restauré dans une base isolée et comparé à l'original.
- [ ] Les durées, responsabilités et fréquence approuvées sont documentées.
- [ ] Aucun secret ni donnée réelle n'est inclus dans l'exercice versionné.
