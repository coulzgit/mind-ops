# Fiches de tâches — Mind Ops

Ces fichiers sont des brouillons d'issues versionnés, pas des issues GitHub créées. Chaque identifiant stable désigne une tâche et une PR ciblée ; les cases décrivent des critères futurs, aucune ne signifie que le travail est terminé. Le [plan](../plan.md) reste la référence globale.

Les prérequis identifiés sont des dépendances de réalisation, non un simple ordre de liste. Les validations de chaque fiche sont exécutées avec sa mise en œuvre ; la validation finale ne les remplace pas. Une décision signalée « à confirmer » doit être approuvée avant l'implémentation concernée ; ne pas inventer de fournisseur ou d'environnement.

| Plan §6 | Fiches |
|---|---|
| 1 — Socle et frontières | [T01 Maven](T01-maven.md), [T02 profils](T02-profils.md), [T03 architecture](T03-architecture.md), [T04 extension email](T04-extension-email.md) |
| 3 — LogService métier | [T05 modèle](T05-modele-logs.md), [T06 analyse](T06-analyse-logs.md), [T07 tickets](T07-tickets.md) |
| 4 — Adaptateurs | [T08 collecte](T08-collecte.md), [T09 persistance](T09-persistance.md), [T10 API logs](T10-api-logs.md), [T11 Jira](T11-jira.md), [T11.1 GitHub Issues](T11.1-github-issue.md), [T29 orchestration LogService](T29-orchestration.md) |
| 5 — RAG | [T12 décisions](T12-decisions-rag.md), [T13 ingestion](T13-ingestion-rag.md), [T14 index](T14-index-rag.md), [T15 recherche](T15-recherche-rag.md), [T16 génération](T16-generation-rag.md), [T17 évaluation](T17-evaluation-rag.md) |
| 6 — MCP | [T18 socle](T18-socle-mcp.md), [T19 outils](T19-outils-mcp.md) |
| 7 — Email | [T04 extension email](T04-extension-email.md) : architecture uniquement |
| 8 — Vue 3 | [T20 socle UI](T20-socle-ui.md), [T21 interface logs](T21-ui-logs.md), [T22 interface RAG](T22-ui-rag.md) |
| 9 — Déploiement | [T23 Compose](T23-compose.md), [T24 observabilité](T24-exploitation.md), [T27 sauvegarde](T27-sauvegarde.md), [T28 sécurité HTTP](T28-securite-http.md), [T25 Render](T25-render.md) |
| 10 — Validation globale | [T26 recette et runbooks](T26-recette.md) |

Les étapes de la plateforme d'agents definies par ADR-001 sont detaillees ici :

| Plan §6 | Fiches |
|---|---|
| 2 — Contrats et SDK | [T30 contrats et SDK agents](T30-agent-contracts.md) |
| 3 — Passerelles et classification | [T31 model-gateway et tool-gateway](T31-agent-gateways.md) |
| 4 — Orchestration déterministe | [T32 orchestrateur persistant](T32-orchestrator.md) |
| 5 — Pilote initial | [T33 Planner, Developer, Reviewer](T33-agent-pilot.md) |
| 6 — Portes Tester et Security | [T34 portes de qualité et sécurité](T34-quality-security-gates.md) |
| 7 — Architect et Deployer | [T35 extension du pilote et déploiement](T35-architect-deployer.md) |

Les écarts de `docs/security/secure-agentic-systems.md` (section 4) sont portés par ces fiches, à planifier selon leurs prérequis ; elles ne modifient pas le plan :

| Écart | Fiches |
|---|---|
| Positionnement : transparence, limites, arrêt et revue | [T36 transparence et contrôle](T36-transparence-controle-agents.md) |
| Identité par agent et moindre privilège | [T37 identité des agents](T37-identite-agents.md) |
| Audit immuable et corrélé | [T38 audit immuable](T38-audit-immuable.md) |
| Red teaming continu et détection d'anomalies | [T39 évaluations d'injection et anomalies](T39-red-teaming-anomalies.md) |
| Chaîne d'approvisionnement des modèles | [T40 chaîne d'approvisionnement des modèles](T40-chaine-approvisionnement-modeles.md) |

T30 à T40 sont des tâches futures non commencées ; leurs critères restent
décochés. T29 décrit exclusivement le flux LogService collecte-analyse-ticket,
pas l'orchestrateur d'agents.
