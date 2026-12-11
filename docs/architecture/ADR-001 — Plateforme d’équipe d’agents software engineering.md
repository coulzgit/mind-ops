# ADR-001 — Plateforme d’équipe d’agents software engineering

Statut : accepté · 11 décembre 2026 · Ousmane Coulbaly

## Contexte et décision

L’entreprise veut une équipe d’agents capable de construire et d’exploiter ses projets, en traitant ses données locales, avec des modèles locaux ou cloud.

Décision : une plateforme sur mesure en Java 21, pilotée par un orchestrator déterministe. Chaque agent est un module Maven. Les agents ne s’appellent jamais entre eux : ils reçoivent une tâche et rendent un résultat typé.

Alternative écartée : GitHub Copilot cloud agent avec GitHub Actions. Elle est plus rapide à mettre en production, mais offre moins de contrôle sur l’hébergement des modèles, les données et la boucle des agents.

## Flux principal entre agents

Le cycle nominal va de la demande au déploiement, avec trois validations humaines : plan, merge et production.

&#91;embedded content: flux nominal · 6 étapes, 3 validations\]

## Contrôles, reprises et escalade

Une porte en échec renvoie la tâche au Developer, avec les preuves de l’échec. Après 3 tentatives, ou si le budget ou le délai est dépassé, la tâche passe à un humain.

&#91;embedded content: boucle de correction · 3 portes\]

| Étape | Porte de sortie | En cas d’échec |
| --- | --- | --- |
| Planner | critères d’acceptation présents, plan approuvé | retour Planner |
| Architect | ADR et contrats validés | retour Architect |
| Developer | build et ArchUnit verts | retour Developer |
| Tester | tests verts | retour Developer |
| Reviewer et Security | aucun finding bloquant | retour Developer |
| Deployer | approbation et health checks | rollback et incident |

## Routage des modèles

L’orchestrator fixe la classification de chaque tâche. L’agent ne peut pas la modifier. Toute donnée dérivée hérite de la classification la plus stricte de ses sources.

- **Confidentiel :** modèle local uniquement, sans repli vers le cloud.
- **Interne :** cloud possible après masquage et accord contractuel.
- **Public ou synthétique :** local ou cloud.

Une classification absente est traitée comme confidentielle.

## Organisation des modules

```
agent-team/
  pom.xml
  contracts/          messages et types partagés
  agent-sdk/          ports communs des agents
  orchestrator/       machine à états, portes, budgets
  agents/
    planner-agent/
    architect-agent/
    developer-agent/
    tester-agent/
    reviewer-agent/
    security-agent/
    deployer-agent/
  model-gateway/      Ollama, vLLM, cloud
  tool-gateway/       MCP, allowlists, audit
  platform-app/       assemblage et configuration
```

&#91;embedded content: dépendances des modules · sens des flèches\]

Une flèche signifie « dépend de ».

Au départ, les modules forment une seule application. Le code produit s’exécute dans des conteneurs isolés. Un agent ne devient un service séparé que si sa charge ou son isolation l’exige.

## Structure d’un module agent

Tous les agents suivent la même structure hexagonale. Exemple avec le Developer :

```
developer-agent/
  src/main/java/com/company/agents/developer/
    domain/
      model/          CodeChange, Patch
      policy/         fichiers et actions autorisés
    application/
      port/in/        HandleTaskUseCase
      port/out/       WorkspacePort, BuildPort
      usecase/        ImplementTaskService
    infrastructure/
      workspace/      Git, bac à sable
      build/          Maven
      config/         câblage Spring
  src/main/resources/prompts/
  src/test/java/
```

| Module agent | Ports sortants propres | Livrable |
| --- | --- | --- |
| planner | BacklogPort | tâches et critères d’acceptation |
| architect | RepositoryReadPort | ADR et contrats |
| developer | WorkspacePort, BuildPort | branche et PR |
| tester | TestRunnerPort | rapport de tests |
| reviewer | DiffReadPort | verdict motivé |
| security | ScannerPort | findings |
| deployer | ReleasePort | release ou rollback |

## Contrats et règles de dépendances

```java
record TaskEnvelope(
    UUID runId, UUID taskId, AgentRole role,
    DataClassification classification,
    List<ArtifactRef> inputs,
    int attempt, Budget budget) {}

record AgentResult(
    UUID taskId, ResultStatus status,
    List<ArtifactRef> artifacts,
    List<Evidence> evidence) {}
```

Règles vérifiées par ArchUnit et Maven :

- Un module agent dépend seulement de contracts et agent-sdk, jamais d’un autre agent.
- Le domaine n’importe ni Spring, ni Spring AI, ni SDK tiers.
- L’orchestrator ne connaît les agents que par les ports de agent-sdk.
- Les accès aux modèles et aux outils passent par les ports ModelGateway et ToolGateway.

## Conséquences et risques

- La plateforme demande de construire et d’exploiter la reprise après panne, l’audit et la sécurité.
- Les modèles locaux peuvent être insuffisants pour le développement autonome : à mesurer sur 20 à 30 tâches réelles avant d’acheter des GPU.
- Une instruction cachée dans un dépôt ou un log peut détourner un agent : les droits sont donc appliqués par le code, pas par le prompt.
- Points ouverts : modèles locaux, matériel, fournisseur cloud et forge Git.

## Mise en œuvre

1. contracts, model-gateway et test prouvant qu’une donnée confidentielle ne sort pas.
2. orchestrator avec état persisté dans PostgreSQL.
3. Planner, Developer et Reviewer sur un dépôt pilote.
4. Tester et Security comme portes bloquantes.
5. Architect et Deployer, puis autonomie élargie selon les métriques.
