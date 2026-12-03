# T08 — Ingérer une source de logs

## Objectif
Récupérer et normaliser les événements d'une première source de logs.

## Inclus
Un adaptateur de collecte, validation des données, mapping vers T05, gestion des erreurs et tests de contrat.

## Exclus
Connecteurs supplémentaires, persistance et classification métier.

## Prérequis
T05 ; faire choisir et documenter la source, son protocole, son accès et les champs attendus.

## Livrables
Adaptateur, configuration non secrète, exemple synthétique et tests.

## Critères d'acceptation
- [ ] Un événement de l'exemple est converti en modèle T05 avec ses champs et sa corrélation.
- [ ] Une entrée invalide et une source indisponible sont signalées sans perte silencieuse.
- [ ] Les tests utilisent une source isolée, sans accès à la production.
