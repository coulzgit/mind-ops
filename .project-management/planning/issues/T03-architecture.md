# T03 — Encadrer les frontières Clean Architecture

## Objectif
Définir et contrôler le sens des dépendances des modules Java.

## Inclus
Organisation domaine/application/adaptateurs, règles ArchUnit et documentation des frontières.

## Exclus
Modèle LogService et contrats métiers détaillés.

## Prérequis
T01.

## Livrables
Structure initiale, règles d'architecture exécutables et documentation concise.

## Critères d'acceptation
- [ ] Les tests ArchUnit interdisent les dépendances du domaine vers Spring, JPA, SDK et couches externes.
- [ ] Les tests interdisent à l'application de dépendre des adaptateurs et contrôlent les packages réellement créés.
- [ ] Les dépendances entre modules fonctionnels passent par des contrats/ports explicites et n'exposent pas leurs détails internes.
- [ ] Une violation représentative fait échouer la règle ; la suite normale passe.
