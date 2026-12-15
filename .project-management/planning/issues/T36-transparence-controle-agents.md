# T36 — Rendre les agents transparents et controlables dans le dashboard

Origine : ecart « Positionnement » de `docs/security/secure-agentic-systems.md`, section 4.

## Objectif
Informer l'utilisateur qu'il interagit avec un systeme agentique, rendre ses
limites et ses actions visibles, et offrir des moyens d'approbation, d'arret et
de revue.

## Inclus
- Mention explicite du caractere agentique des runs et des resultats affiches.
- Presentation des limites connues : capacites, incertitudes, perimetre autorise.
- Affichage lisible des actions envisagees, des demandes d'approbation humaine
  (plan, merge, production) et des resultats avec leurs preuves.
- Commandes protegees d'interruption d'un run et de revue des decisions.
- Contrat de presentation fourni par l'orchestrateur ; aucune logique metier
  dans l'interface.

## Exclus
Implementer l'orchestrateur, decider des seuils ou politiques d'approbation,
afficher des secrets ou des contenus classes Confidential, action
d'approbation automatique.

## Prerequis
T20 ; T32 (etat des runs, portes humaines) ; politique d'affichage des limites
approuvee.

## Livrables
Composants du dashboard, contrat de lecture des runs, tests frontend et
documentation utilisateur.

## Criteres d'acceptation
- [ ] Tout run et tout resultat affiche indique qu'ils sont produits par un
  systeme agentique.
- [ ] Une action en attente d'approbation est visible avant execution, avec son
  risque et ses preuves, et ne s'execute pas sans validation humaine.
- [ ] Un utilisateur autorise peut interrompre un run ; l'arret est trace et
  empeche tout nouvel appel d'agent.
- [ ] Les limites et incertitudes sont visibles sans divulguer de secret.
- [ ] Les tests n'appellent aucun modele ni service reel.

## Decisions encore ouvertes
Formulation de la divulgation, roles autorises a interrompre un run et niveau
de detail des preuves affichees : a confirmer avant implementation.
