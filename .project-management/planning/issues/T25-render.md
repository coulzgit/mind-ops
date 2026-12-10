# T25 — Préparer le déploiement Render

## Objectif
Rendre déployable l'ensemble des services retenus sur Render.

## Inclus
Déclaration des services, variables et secrets externes, migrations, TLS, health checks et procédure de déploiement.

## Exclus
Création de compte, déploiement réel ou mise en production sans autorisation.

## Prérequis
T23, T24, T27 et T28 ; confirmer services Render, ressources, domaines, accès et budget.

## Livrables
Configuration Render non secrète et procédure de déploiement et retour arrière.

## Critères d'acceptation
- [ ] La configuration répertorie chaque service, variable requise, health check et étape de migration.
- [ ] Le guide décrit comment vérifier une installation et revenir à la version précédente.
- [ ] La configuration est validée par l'outil disponible ou par un déploiement de test autorisé ; sinon le blocage est documenté.
