# T38 — Definir un audit immuable et correle des decisions d'agents

Origine : ecart « Audit immuable et correle » de `docs/security/secure-agentic-systems.md`, section 4.

## Objectif
Tracer de facon immuable et correlee les decisions, appels d'outils,
parametres et resultats des agents pour l'audit et la reponse a incident.

## Inclus
- Format d'evenement d'audit type : run, tentative, role, identite, outil,
  decision, classification, resultat et identifiant de correlation.
- Stockage en ajout seul et detection d'alteration, dans une configuration
  dediee.
- Redaction des secrets et des contenus classes avant ecriture.
- Correlation entre l'orchestrateur, les gateways et les agents.

## Exclus
Choix d'une plateforme d'observabilite externe, journalisation de contenus
Confidential, modification de l'audit existant de LogService.

## Prerequis
T30 ; T31 ; decision approuvee sur le stockage et la duree de conservation ;
a realiser avant ou avec T32.

## Livrables
Contrat d'evenement, port d'audit, adaptateur de stockage, tests
d'immuabilite et de correlation.

## Criteres d'acceptation
- [ ] Chaque decision, appel d'outil et escalade produit un evenement correle.
- [ ] Un evenement ecrit ne peut etre ni modifie ni supprime par l'application ;
  une alteration est detectee.
- [ ] Aucun secret ni contenu Confidential n'apparait dans l'audit.
- [ ] Un run est reconstituable a partir de son identifiant de correlation.
- [ ] Les tests utilisent une base de test dediee, sans service reel.

## Decisions encore ouvertes
Stockage (PostgreSQL dedie ou autre), duree de conservation et mecanisme de
detection d'alteration : a decider.
