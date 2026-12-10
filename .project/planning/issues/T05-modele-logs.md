# T05 — Modéliser les événements de log

## Objectif
Définir le modèle métier normalisé d'un événement serveur ou applicatif.

## Inclus
Identité, source, environnement, horodatage, niveau, service, corrélation, message et métadonnées ; invariants et champs optionnels explicités.

## Exclus
Collecte, stockage et classification.

## Prérequis
T03.

## Livrables
Objets métier et tests unitaires sans Spring.

## Critères d'acceptation
- [ ] Des tests couvrent un événement valide et le rejet des valeurs obligatoires absentes ou invalides.
- [ ] Les champs facultatifs et règles de normalisation sont documentés et testés.
- [ ] Les règles d'architecture de T03 passent.
