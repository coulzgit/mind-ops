# T04 — Décrire le point d'extension AnalyzerEmail

## Objectif
Réserver une frontière indépendante pour une future analyse d'emails.

## Inclus
Documenter responsabilités, contrats envisagés, isolation, échanges et configuration future, avec un schéma de dépendances.

## Exclus
Collecte, analyse, normalisation ou envoi d'emails, activation d'un adaptateur et cas d'utilisation exécutables.

## Prérequis
T03 ; tenir compte des contrats réels sans présumer leur existence.

## Livrables
Note d'architecture et exemples de contrats non exécutables, hors sources applicatives.

## Critères d'acceptation
- [ ] La note identifie le point d'entrée, les ports envisagés et le sens des dépendances.
- [ ] Elle décrit comment ajouter l'extension sans importer ses adaptateurs dans le domaine existant.
- [ ] Aucun traitement email ni service actif n'est ajouté.
