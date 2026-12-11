# T30 — Definir les contrats et le SDK agents

## Objectif
Fournir les contrats types communs aux agents et a l'orchestrateur sans
coupler les modules agents entre eux.

## Inclus
- Definir `TaskEnvelope`, `AgentResult`, `AgentRole`, `DataClassification`,
  `ArtifactRef`, `Evidence` et les erreurs/status necessaires.
- Definir un port entrant de traitement de tache pour chaque agent et les
  ports sortants propres a ses besoins (workspace, build, backlog, depot,
  tests, scans ou release).
- Documenter versionnement, correlation, idempotence, validation des champs
  obligatoires et frontieres du module `contracts`/`agent-sdk`.
- Integrer ces artefacts au reacteur Maven existant sans creer un second build.

## Exclus
Orchestration, appels entre agents, choix d'un transport, fournisseur de
modele ou implementation d'adaptateurs externes.

## Prerequis
T01 et T03 ; ADR-001 approuve.

## Livrables
Contrats et ports Java neutres, tests de validation/compatibilite et regles
ArchUnit/Maven interdisant les dependances d'un agent vers un autre.

## Criteres d'acceptation
- [ ] Un envelope valide contient les identifiants de run/tache, role,
  classification, artefacts d'entree, tentative et budget.
- [ ] Un resultat type contient le statut, artefacts et preuves lies a la
  tache ; les entrees invalides sont refusees explicitement.
- [ ] Une classification absente est normalisee en `CONFIDENTIAL` a la
  frontiere de confiance ; une donnee derivee herite de la classification la
  plus stricte de ses sources.
- [ ] Chaque agent depend uniquement de `contracts` et `agent-sdk`, jamais
  d'un autre module agent ; le domaine reste independant des frameworks.
- [ ] Les fixtures prouvent qu'une dependance inter-agent interdite echoue et
  qu'une implementation conforme est acceptee.

## Decisions encore ouvertes
La representation exacte d'un artefact (reference/stockage), les schemas de
versionnement, la semantique de comptage des tentatives et celle des budgets
doivent etre approuves avant gel du contrat.
