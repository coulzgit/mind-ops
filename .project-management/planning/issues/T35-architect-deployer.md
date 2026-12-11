# T35 — Ajouter Architect et Deployer sous portes humaines

## Objectif
Etendre le pilote aux agents Architecture et Deployer tout en preservant les
validations humaines et la capacite de rollback.

## Inclus
- Agent Architect qui produit/revise ADR et contrats et gate le Developer.
- Agent Deployer via `ReleasePort` ; verification de l'approbation humaine,
  health checks, rollback et incident.
- Audit des decisions, preuves et changements d'etat.
- Validation en environnement isole avec release simulee.

## Exclus
Mise en production automatique, forge ou fournisseur non approuve, et
elargissement d'autonomie sans mesure ni decision explicite.

## Prerequis
T34 ; environnement isole et contrats de release approuves.

## Livrables
Agents, orchestration des portes Architecture/production et tests de rollback
non destructifs.

## Criteres d'acceptation
- [ ] L'Architect doit valider ADR et contrats avant l'etape Developer ; un
  rejet retourne au Planner ou Architect selon la porte.
- [ ] Le Deployer refuse toute release sans approbation humaine tracee.
- [ ] Un health check en echec declenche rollback simule et incident avec
  preuves ; aucun succes n'est rapporte.
- [ ] Aucune transition de production n'est declenchee par un prompt ou un
  appel direct d'agent.
- [ ] Les tests n'executent aucune action sur un environnement reel.
