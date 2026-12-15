# T39 — Evaluer en continu les injections et detecter les anomalies

Origine : ecart « Red teaming et anomalies » de `docs/security/secure-agentic-systems.md`, section 4.

## Objectif
Rejouer regulierement des evaluations d'injection de prompt et de detournement
d'objectif, et detecter les comportements suspects des agents.

## Inclus
- Jeu d'evaluations versionne sous `ai/` : injections directes et indirectes
  (documents RAG, logs, emails, tickets, resultats d'outils), detournement
  d'objectif et invocation d'outils hors perimetre.
- Execution repetable sur doubles deterministes, avec rapport et seuils
  approuves.
- Detection d'anomalies fondee sur l'audit : tentatives de contournement
  repetees, appels inhabituels, derive de comportement.
- Reutiliser le harnais de `ai/rag/eval/` lorsqu'il est present.

## Exclus
Tester des systemes reels ou de production, envoyer des donnees Confidential
au cloud, seuils non approuves, blocage automatique sans decision humaine.

## Prerequis
T17 ; T31 ; T38 ; seuils et jeux d'attaque approuves.

## Livrables
Jeu d'evaluations, runner, regles de detection, rapports et tests.

## Criteres d'acceptation
- [ ] Les injections directes et indirectes du jeu sont refusees ou neutralisees
  par les controles deterministes, pas seulement par le prompt.
- [ ] Un appel d'outil hors perimetre declenche un refus et un evenement d'audit.
- [ ] Un schema de contournement repete est signale a un humain.
- [ ] Le rapport distingue un controle non execute d'un controle reussi.
- [ ] Aucune execution n'appelle de service reel ni n'expose de secret.

## Decisions encore ouvertes
Seuils de detection, frequence d'execution et jeux d'attaque : a approuver.
