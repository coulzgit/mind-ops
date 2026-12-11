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

## Decisions fermees par ADR-001
- **Artefacts :** les contrats transportent une reference logique immuable
  (`artifactId`, `version`) avec digest SHA-256, type MIME, taille,
  classification et provenance. Le contenu et les details de stockage restent
  hors contrat ; un port autorise verifie les droits, l'integrite et la
  classification avant resolution. Toute reference invalide produit une erreur
  explicite, sans contenu de remplacement.
- **Versionnement :** chaque contrat porte un `contractId` stable et une
  version de schema `major.minor`, independante de Maven et des versions
  d'artefacts. Les evolutions additives compatibles incrementent `minor`, les
  evolutions incompatibles `major` ; une version majeure non prise en charge
  est refusee explicitement. Les adaptations restent aux frontieres.
- **Tentatives :** `attempt` compte les executions metier d'une tache, a partir
  de `1`, et est attribue/persiste par l'orchestrateur. Apres trois executions
  infructueuses au total, aucune quatrieme execution agentique n'est lancee et
  le run est escalade avec ses preuves. Les retries techniques idempotents
  sont distincts et bornes par une politique explicite ; l'idempotence empeche
  de repeter un effet deja applique.
- **Budgets :** toute execution a une echeance UTC, une duree maximale et des
  plafonds finis et positifs d'appels modele, d'appels outils et de tokens
  d'entree/sortie cumules. Le cout financier peut rester absent tant que les
  fournisseurs et la mesure ne sont pas definis ; s'il est fourni, montant et
  devise sont explicites. L'orchestrateur et les gateways mesurent et
  reservent les consommations avant appel, limitent chaque sous-tache au
  reliquat et interdisent a l'agent d'augmenter/reinitialiser son budget. A
  epuisement, les nouveaux appels s'arretent, le run passe a
  `BUDGET_EXHAUSTED` et est escalade sans succes de substitution.
