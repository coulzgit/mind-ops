# T02 — Isoler les profils de configuration

## Objectif
Séparer les configurations de développement, test et production sans secrets versionnés.

## Inclus
Profils Spring `dev`, `test`, `prod`, validation des variables obligatoires et exemples non secrets.

## Exclus
Provisionnement Render et implémentation des adaptateurs PostgreSQL.

## Prérequis
T01.

## Livrables
Configurations de profils, exemples de variables et tests de chargement.

## Critères d'acceptation
- [ ] Un test charge chaque profil avec des valeurs de test appropriées.
- [ ] Une variable obligatoire absente en production produit une erreur explicite au démarrage.
- [ ] Aucun identifiant réel ni secret n'est inclus dans les fichiers versionnés.
