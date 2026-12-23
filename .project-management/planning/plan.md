# Plan d'execution - Mind Ops Agent Platform

## 1. Objectif

Construire une plateforme d'agents specialises en software engineering, sur
Java 21 et Maven, qui recoit des taches, coordonne leur execution et retourne
des resultats types avec preuves. Mind Ops conserve ses capacites IT Ops
(logs, tickets, RAG et interface) comme modules fonctionnels ; leur integration
dans les workflows agents ne se fait que par contrats explicites et en cas de
besoin valide.

La decision approuvee est [ADR-001](../../docs/architecture/ADR-001%20%E2%80%94%20Plateforme%20d%E2%80%99%C3%A9quipe%20d%E2%80%99agents%20software%20engineering.md).
Elle definit une application modulaire initiale avec un orchestrateur
deterministe, des contrats types, des passerelles modeles/outils et des portes
de validation humaines. Les choix de fournisseur cloud, modele local,
materiel et forge Git restent ouverts. Le module `AnalyzerEmail` est reserve a
l'architecture et n'est pas implemente sans tache validee.

Les integrations Jira et MCP Server sont traitees comme des ports d'infrastructure. Elles ne doivent jamais entrer directement dans les entites, services de domaine ou cas d'utilisation.

## 2. Architecture cible

Le monorepo reste separe des sources applicatives et des ressources destinees aux agents IA:

```text
mind-ops/
  pom.xml
  docker-compose.yml
  README.md
  .project-management/
    planning/
      plan.md
      issues/
  .github/
    copilot-instructions.md
    agents/
    prompts/
    skills/
  docs/
    architecture/
    runbooks/
  ai/
    copilot/
      instructions/
      prompts/
      mcp/
        servers/
    rag/
      sources/
      corpus/
      eval/
  log-service/
    src/main/java/com/mindops/logservice/
      domain/
        model/
        service/
        exception/
      application/
        port/in/
        port/out/
        usecase/
      infrastructure/
        web/
        persistence/
        collector/
        messaging/
        config/
    src/main/resources/
    src/test/java/
  core-service/
    src/main/java/com/mindops/core/
      CoreServiceApplication.java
      config/
    src/main/resources/
    src/test/java/
  rag-service/
    src/main/java/com/mindops/ragservice/
    src/test/java/com/mindops/ragservice/
  frontend/
    src/
      domain/
      application/
      infrastructure/
      presentation/
    tests/
  deploy/
    render/
  integration/
    mcp/
    jira/
```

Chaque module Java devra respecter strictement ces niveaux:

- `domain`: entites, value objects, regles metier, ports sans dependance Spring.
- `application`: cas d'utilisation et orchestration; depend uniquement du domaine.
- `infrastructure`: adaptateurs HTTP, JPA, collecte, messagerie, clients externes et configuration Spring.
- `presentation`: controleurs REST, DTO HTTP et mappers.

L'equipe d'agents ciblee comprend les roles Planner, Architect, Developer,
Tester, Reviewer, Security et Deployer, ainsi que l'`orchestrator-service`.
`contracts` et `agent-sdk` fournissent les types input/output et ports communs ;
`model-gateway` et `tool-gateway` isolent les modeles et outils. Ces noms
decrivent les responsabilites ciblees, pas des modules deja implementes. Ils
seront integres au reacteur Maven existant plutot que dans un second build
imbrique sans decision dediee. `analyzer-service` reste un module/capacite a
specifier ; `dashboard-service` reste une capacite de presentation et
d'operations, pas un agent autonome tant que ses contrats ne sont pas definis.

`core-service` est une exception de composition : point d'execution, assemblage
des modules et configurations globales telles que la securite transversale.
Il ne porte ni controleurs, DTO, modeles metier ou applicatifs, ni presentation
ou cas d'utilisation fonctionnels. Ces composants restent dans le module
fonctionnel concerne ; le RAG conserve ses ports et contrats dans son propre
perimetre. Cette organisation est une cible : les ecarts existants sont a
traiter dans des taches dediees, sans les declarer resolus ici.

Les dependances vont uniquement des couches externes vers les couches internes.
Aucun package `domain` ne doit importer Spring, JPA, PostgreSQL ou des clients
GenAI. Les communications entre modules passent par des contrats input/output
exposes via des ports ; DTO et evenements ne sont que des representations
adaptees aux frontieres, jamais un acces aux classes d'infrastructure d'un
autre module.

### Collaboration des modules et de l'equipe d'agents

La cible est un environnement unique d'ingenierie logicielle avec des roles
agents Planner, Architect, Developer, Tester, Reviewer, Security et Deployer,
coordonne par `orchestrator-service`. `rag-service` et `analyzer-service`
restent des capacites fonctionnelles ; `dashboard-service` une capacite de
presentation et d'operations. Ils ne sont pas qualifies d'agents autonomes sans
contrats de role approuves. Cette cible ne signifie pas que les modules,
agents ou executables existent deja, ni qu'ils seront deployes separement.

`orchestrator-service` coordonne les workflows de l'equipe en invoquant les
capacites des modules par leurs contrats et ports. Il ne contourne pas leurs
frontieres et n'absorbe pas leurs responsabilites metier. Il est distinct de
`core-service` : celui-ci reste le point de composition technique et ne porte
pas l'orchestration fonctionnelle des agents.

Les agents ne s'appellent jamais entre eux. Seul l'orchestrateur declenche un
agent via son port entrant (par exemple `HandleTaskUseCase` dans l'ADR) et lui
transmet un `TaskEnvelope` ; l'agent retourne un `AgentResult` type. Les ports
sortants d'un agent representent uniquement ses besoins propres (workspace,
build, backlog, lecture de depot, test, scan ou release) et sont raccordes aux
passerelles correspondantes, jamais a un autre agent. Les integrations de
capacites partagees telles que RAG passent egalement par les ports et contrats
dont l'orchestrateur controle l'usage.

Les contrats precisent les entrees, sorties, erreurs, preuves et garanties
utiles au cas d'usage, ainsi que les exigences applicables d'identite,
d'autorisation, de correlation, de versionnement et d'idempotence. Ils sont
mappes aux frontieres et n'exposent ni types d'infrastructure ni donnees sans
besoin. Un module ne depend pas des modeles domaine, cas d'utilisation,
adaptateurs, entites de persistance ou configurations internes d'un autre.
Les adaptateurs traduisent les contrats ; le point de composition assemble
les implementations. L'appel en processus, HTTP, messagerie ou tout autre
transport reste un choix d'adaptateur a decider selon le deploiement ; aucun
transport n'est impose. Cette regle s'applique egalement a `rag-service`.

### Classification et controle des sorties

L'orchestrateur fixe la classification ; les agents ne peuvent pas la
reduire. Une classification absente est `Confidentiel` par defaut et toute
donnee derivee herite de la classification la plus stricte de ses sources.
Les donnees confidentielles restent locales, sans repli vers un fournisseur
cloud, meme en cas d'echec local. Les donnees internes ne peuvent utiliser le
cloud qu'apres masquage et accord contractuel ; les donnees publiques ou
synthetiques peuvent suivre une route locale ou cloud approuvee. Ces controles
sont appliques par le code et les passerelles, jamais par les prompts seuls.

### Portes humaines et reprises

Les validations humaines obligatoires couvrent l'approbation du plan, le merge
et la mise en production. Une porte en echec renvoie le travail au Developer
avec les preuves ; apres trois tentatives, ou si le budget ou le delai est
depasse, l'orchestrateur escalade vers un humain. La semantique exacte du
comptage des tentatives et les types de budget doivent etre contractualises
avant l'implementation. Le Deployer verifie l'approbation, les health checks
et declenche un rollback/incident si necessaire.

Les adaptateurs Jira et MCP Server restent en infrastructure:

- `domain`: aucune dependance a Jira, MCP, HTTP ou SDK tiers.
- `application`: ports `BacklogTicketPublisherPort`, `McpToolGateway` et cas d'utilisation d'execution autorisee.
- `infrastructure`: adaptation REST Jira, adaptateur MCP Server, mapping des erreurs, retries, timeouts et credentials.
- `ai/copilot/mcp/`: descriptions techniques de serveurs MCP, configuration et allowlists hors du code source.
- `integration/jira/`: documentation de mapping, schemas Jira et configurations non secretes.

## 3. Perimetres fonctionnels

Les phases fonctionnelles ci-dessous decrivent les capacites du produit ;
elles ne remplacent pas l'ordre global de realisation de la section 6. Les
etapes T30-T35 de la plateforme d'agents passent avant le raccordement des
capacites metier existantes, qui reste conditionne a un besoin contractuel.

### Phase 1 - Socle Maven et build

- Corriger la coherence des identifiants Maven entre le parent et les modules.
- Verifier Java 21, Maven Wrapper et les versions des plugins.
- Definir les profils `dev`, `test` et `prod`.
- Ajouter les dependencies PostgreSQL, validation, test et Mockito uniquement dans les modules les necessitant.
- Verifier une construction Maven reproductible.

### Phase 2 - LogService

- Recuperer les metadonnees du serveur et de l'application.
- Normaliser les logs et les evenements entrants.
- Identifier les donnees minimales requises: source, environnement, horodatage, niveau, service, trace/correlation id, message, stack trace et metadonnees.
- Classifier les incidents par niveau, famille d'erreur et criticite.
- Determiner une recommandation initiale sans laisser un resultat IA agir directement sur la production.
- Creer un ticket backlog avec identifiant, resume, evidence, severite, recommandation et statut.
- Exposer des ports pour la persistence, la classification, le publisher de tickets et les sources de logs.
- Tester les regles metier sans Spring, puis tester les adaptateurs avec des tests d'integration.
- Publier les tickets via un port `BacklogTicketPublisherPort`, avec un adaptateur Jira comme implementation initiale.
- Utiliser Jira comme systeme back log humain; l'IA ne doit pas modifier arbitrairement les statuts, priorites ou transitions sensibles sans validation.

### Phase 2 bis - Serveur MCP

- Definir un MCP Server comme passerelle entre GitHub Copilot, les outils autorises et les cas d'utilisation Mind Ops.
- Exposer uniquement des outils MCP a privileges minimaux: lecture des logs normalises, creation ou consultation de tickets, recherche RAG et verification de sante.
- Ne pas exposer directement les repositories, credentials, bases de donnees ou operations destructives.
- Valider l'identite et les permissions pour chaque appel MCP.
- Ajouter allowlist des outils, timeouts, audit des appels, redaction des secrets et journalisation traceable.
- Fournir une configuration MCP non secreete sous `ai/copilot/mcp/servers/` et l'implementation sous les couches infrastructure.

### Phase 3 - Core RAG

- Definir les ports applicatifs du RAG et les contrats de recherche dans le module fonctionnel RAG, hors de `core-service`.
- Indexer les documentations techniques, logs normalises, runbooks et tickets authorises.
- Conserver les metadata, partitions, sources et dates d'indexation.
- Recuperer uniquement les fragments pertinents et autorises pour le contexte GenAI.
- Proposer une citation des sources dans chaque reponse.
- Definir des limites de prompt, des garde-fous, une politique de redaction et un mode no-answer.
- Mesurer la qualite avec un jeu d'evaluation versionne sous `ai/rag/eval/`.

### Phase 4 - AnalyzerEmail

- Prevoir et documenter une extension independante, ses contrats envisages et ses limites.
- Hors du perimetre actuel : implementer la collecte, l'analyse, la normalisation, l'activation ou l'integration des emails. Une demande validee ulterieure sera necessaire.

### Phase 5 - Interface Vue 3

- Afficher les logs normalises, analyses, severites et tickets.
- Permettre la recherche RAG avec affichage des sources.
- Afficher clairement les resultats proposed by IA et les actions humaines requises.
- Communiquer avec le backend via une API REST documentee.
- Conserver l'UI sans logique metier JavaScript pour les regles critiques.

### Phase 6 - Production

- Dockeriser chaque executable et exposer des health checks.
- Utiliser PostgreSQL en local et sur Render.
- Externaliser toutes les configurations sensibles via des variables d'environnement.
- Ne jamais stocker les secrets dans Git, Docker Compose ou les fichiers IA.
- Definir les migrations de schema, sauvegardes, retention des logs et limites de ressources.
- Mettre en place les profils de production, CORS strict, TLS, timeouts et observabilite.

## 4. Organisation des fichiers IA

Le pilotage du projet reste dans `.project-management/planning/`. Les instructions,
agents, prompts et configurations attendus par GitHub Copilot restent dans
`.github/`, aux emplacements reconnus par les outils. Les autres ressources IA,
notamment celles du RAG, restent sous `ai/` hors des repertoires `src/main` et
`src/test`.

- `.github/copilot-instructions.md`, `.github/agents/` et `.github/skills/`:
  instructions, agents et procédures reconnues par GitHub Copilot.
- `.github/skills/`: procedures specialisees reutilisables, chacune dans son
  dossier avec un fichier `SKILL.md`, sans remplacer les agents ou les prompts.
- `ai/copilot/instructions/`: eventuelles instructions techniques reutilisables,
  autres que les fichiers reconnus par GitHub Copilot.
- `ai/copilot/prompts/`: eventuels prompts reutilisables hors de GitHub Copilot.
- `ai/copilot/mcp/servers/`: declarations MCP, noms d'outils, allowlists et instructions d'utilisation non secretes.
- `ai/rag/sources/`: sources autorisees a ingérer.
- `ai/rag/corpus/`: representations generées, si elles sont necessaires.
- `ai/rag/eval/`: jeux de test et resultats.
- `integration/jira/`: mapping des champs, workflows autorises et schemas non secrets.
- `integration/mcp/`: contrats d'integration et documentation operationnelle.

Les artefacts generes ne doivent pas etre commites avec les sources sauf exceptions documentees.

## 5. Qualite et validation

- Mockito pour les ports et dependances externes.
- Tests unitaires du domaine et des cas d'utilisation.
- Tests d'adaptateurs persistence, web et clients externes.
- Tests d'integration principaux avec PostgreSQL ou Testcontainers.
- Verification des couches Clean Architecture via ArchUnit ou une verification equivalent.
- Couverture cible: domaine et application prioritaires, pas de seuil superficiel sur les adaptateurs.
- Evaluation RAG avec precision de retrieval, citations valides et refus hors contexte.
- Tests des adaptateurs Jira et MCP avec doubles mocks, puis tests d'integration contractuels.
- Tests de permissions MCP, validation des entrees, redaction des sorties, timeouts et journalisation d'audit.
- Validation des mappings Jira: projet, issue type, severite, composants, labels et workflow.
- Build Maven, tests backend, build frontend et construction Docker en validation finale.

## 6. Ordre d'execution

L'ordre ci-dessous integre l'ordre de mise en oeuvre d'ADR-001. Les fiches
existantes LogService, RAG, MCP, interface et deploiement restent valides ;
elles ne sont ni declarees terminees ni dupliquees. Leurs integrations avec
l'equipe d'agents dependent de T30/T31 et d'un besoin contractuel reel.

1. Stabiliser le socle Maven et les profils (T01/T02), puis les frontieres
   Clean Architecture et dependances de modules (T03). Conserver le travail
   fonctionnel valide existant et ses preuves.
2. Definir `contracts` et `agent-sdk` (T30), notamment `TaskEnvelope`,
   `AgentResult`, `AgentRole`, `DataClassification`, `ArtifactRef`, `Evidence`,
   ports entrants agents et garanties d'echange. Les champs obligatoires,
   erreurs, versions, correlation et idempotence sont explicites.
3. Ajouter les `model-gateway` et `tool-gateway` (T31) et prouver par test
   qu'aucune donnee Confidentielle ne sort vers le cloud, y compris via un
   fallback. Tester l'absence de classification, l'heritage du niveau le plus
   strict et les allowlists/outils. Les adaptateurs concrets qui exigent un
   fournisseur restent bloques jusqu'a approbation.
4. Implementer `orchestrator-service` (T32) comme machine a etats deterministe,
   avec etat persiste PostgreSQL, appels d'agents via `agent-sdk`, budget,
   delai, tentatives, preuves, audit et escalade humaine. Sa persistance doit
   utiliser une configuration de stockage dediee sans modifier les deux
   configurations PostgreSQL existantes.
5. Realiser le pilote Planner, Developer et Reviewer (T33) sur un depot
   synthetique/isole. Jusqu'a l'ajout de l'agent Architect a l'etape 7, le
   Developer ne demarre qu'avec un ADR/contrat d'architecture approuve par un
   humain. Les modifications et merges reels ne sont pas automatiques.
6. Ajouter Tester et Security comme portes bloquantes (T34), avec preuves
   reproductibles, retour au Developer et escalade apres trois tentatives ou
   depassement budget/delai.
7. Ajouter l'agent Architect et le Deployer (T35). Une fois disponible,
   l'Architect valide ADR et contrats avant l'etape Developer ; le Deployer
   exige une approbation humaine avant production et gere health checks,
   rollback et incident.
8. Poursuivre les capacites metier existantes : LogService (T05-T11/T29),
   RAG (T12-T17), MCP (T18/T19) et presentation Dashboard/Vue (T20-T22).
   Raccorder ces capacites a `tool-gateway` uniquement par ports et contrats
   autorises. La configuration PostgreSQL existante reste distincte et
   inchangee.
9. Preparer l'exploitation et le deploiement (T23-T28) avec isolation des
   processus/containers pour le code produit. Un agent/module ne devient un
   service deploye separement que si la charge ou l'isolation le justifie.
10. Executer la recette globale, les evaluations RAG, les verifications
    d'architecture, de securite, de reprise et les runbooks (T26), sans
    declarer les portes ou phases terminees sans leurs preuves.

Les fiches atomiques, leurs prerequis et leurs criteres de validation sont dans [l'index des taches](issues/README.md). Les tests propres a chaque tache sont realises avec celle-ci ; l'etape 10 est une validation d'ensemble, pas un report des tests.

## 7. Criteres d'acceptation

- Le projet compile avec Java 21 et Maven Wrapper.
- Les modules n'ont aucune importation descendante depuis le domaine.
- LogService normalise, analyse, classifie et cree un ticket tracable.
- Les incidents peuvent etre publies dans Jira via un adaptateur configurable et reversible.
- Les outils MCP sont restreints, authentifiés, audites et ne donnent aucun acces destructif direct.
- Le RAG retourne des reponses citablees et refuse les informations hors contexte.
- Le point d'extension AnalyzerEmail est documente sans imposer de modification au domaine central ; son implementation et son activation sont hors perimetre.
- Vue 3 affiche les analyses et les sources RAG.
- Docker Compose demarre l'ensemble requis localement.
- Render dispose des variables, migrations, health checks et instructions de deploiement.
- Aucun secret ni fichier destine aux agents IA ne se trouve dans les dossiers source.
- Aucun agent ne peut appeler un autre agent directement ; seul l'orchestrateur coordonne leurs contrats input/output.
- L'absence de classification est traitee comme Confidentiel et aucune donnee confidentielle ne peut etre envoyee au cloud ni y etre repliee.
- L'orchestrateur persiste son etat, applique les budgets/delais/tentatives et escalade vers un humain selon ADR-001.
- Les approbations humaines du plan, du merge et de la production sont imposees par le code et ne peuvent etre contournees par un prompt.
