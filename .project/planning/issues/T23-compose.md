# T23 — Démarrer la plateforme en local avec Compose

## Objectif
Fournir un environnement local reproductible avec PostgreSQL.

## Inclus
Images des exécutables existants, Compose, variables d'exemple, démarrage ordonné et health checks.

## Exclus
Déploiement Render, secrets réels et services non implémentés.

## Prérequis
T02, T08, T09, T10, T11, T16, T19, T21, T22 et T29 ; les dépendances impliquent les prérequis de ces fiches.

## Livrables
Dockerfiles, Compose et guide de démarrage local.

## Critères d'acceptation
- [ ] `docker compose config` valide la configuration documentée.
- [ ] Un démarrage depuis une base vide rend les services déclarés sains et applique les migrations.
- [ ] La procédure d'arrêt et de redémarrage conserve les données selon la configuration documentée, sans secrets versionnés.
