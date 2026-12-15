# T37 — Attribuer une identite et des permissions minimales a chaque role agent

Origine : ecart « Identite par agent » de `docs/security/secure-agentic-systems.md`, section 4.

## Objectif
Donner a chaque role agent une identite propre et verifiable, avec refus par
defaut et permissions limitees aux outils et donnees necessaires.

## Inclus
- Identite dediee par role (Planner, Architect, Developer, Tester, Reviewer,
  Security, Deployer), portee par les contrats `TaskEnvelope` et `AgentResult`.
- Modele de permissions RBAC/ABAC en refus par defaut, par role et par outil.
- Controle de ces permissions dans `ToolGateway` et dans l'orchestrateur, de
  facon deterministe et independante des prompts.
- Refus et trace de tout appel hors permission, sans divulguer de secret.

## Exclus
Choix d'un fournisseur d'identite, secrets reels, permissions partagees entre
roles, appels directs entre agents.

## Prerequis
T30 ; T31 ; decision approuvee sur le mecanisme d'identite et les roles.

## Livrables
Contrat d'identite, politique de permissions, verification dans les gateways et
tests de refus.

## Criteres d'acceptation
- [ ] Un role sans permission explicite pour un outil est refuse.
- [ ] Une identite absente, invalide ou usurpee est refusee et tracee.
- [ ] Les permissions d'un role ne sont pas heritees par un autre.
- [ ] Le controle est impose par le code et teste sans modele ni service reel.
- [ ] Aucune trace ne contient de secret ni de contenu sensible.

## Decisions encore ouvertes
Mecanisme d'identite (jetons, certificats ou autre), granularite RBAC/ABAC et
source de verite des permissions : a decider, aucune n'est approuvee.
