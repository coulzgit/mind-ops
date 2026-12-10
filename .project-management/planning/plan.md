# Plan d'execution - Mind Ops RAG

## 1. Objectif

Construire une plateforme IT Ops deployable en production pour ingester des metadonnees de logs, analyser et classifier les incidents, proposer des tickets backlog, et alimenter un assistant RAG exploitable depuis une interface Vue 3.

Le socle initial comprend Java 21, Spring Boot, Maven, Clean Architecture, DDD, PostgreSQL, Docker Compose, RAG, GenAI et Render. Le module `AnalyzerEmail` est reserve a l'architecture afin de rester extensible sans melanger ses responsabilites avec celles de `log-service`.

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

La cible est un environnement unique d'ingenierie logicielle avec un
`orchestrator-service` et des agents specialises portes par des modules
fonctionnels distincts : `rag-service`, `analyzer-service`,
`developer-service`, `planner-service`, `architecte-service`,
`tester-service`, `reviewer-service`, `security-service`,
`deployment-service` et `dashboard-service`. Cette liste decrit la cible ;
elle ne signifie pas que ces modules, agents ou executables existent deja,
ni qu'ils seront deployes separement.

`orchestrator-service` coordonne les workflows de l'equipe en invoquant les
capacites des modules par leurs contrats et ports. Il ne contourne pas leurs
frontieres et n'absorbe pas leurs responsabilites metier. Il est distinct de
`core-service` : celui-ci reste le point de composition technique et ne porte
pas l'orchestration fonctionnelle des agents.

Un module ne communique avec un autre que lorsqu'un besoin fonctionnel reel le
requiert, et uniquement au travers de contrats explicites input/output exposes
par des ports entrants et sortants. Le module appelant depend de son port
sortant ; le module fournisseur expose son port entrant. Les adaptateurs
traduisent et relient ces contrats ; le
point de composition assemble les implementations sans faire dependre les
couches internes d'un protocole ou d'un fournisseur.
Aucun module ne depend des modeles domaine, cas d'utilisation, adaptateurs,
entites de persistance ou configurations internes d'un autre module.

Les contrats precisent les entrees, sorties, erreurs et garanties utiles au
cas d'usage, ainsi que les exigences applicables d'identite, d'autorisation,
de correlation, de versionnement et d'idempotence. Ils sont mappes aux
frontieres et n'exposent ni types d'infrastructure ni donnees sans besoin.
L'appel en processus, HTTP, messagerie ou tout autre transport reste un choix
d'adaptateur a decider selon le deploiement ; aucun transport n'est impose par
ce principe. Ce cadre s'applique egalement a `rag-service` vis-a-vis des
futurs modules.

Les adaptateurs Jira et MCP Server restent en infrastructure:

- `domain`: aucune dependance a Jira, MCP, HTTP ou SDK tiers.
- `application`: ports `BacklogTicketPublisherPort`, `McpToolGateway` et cas d'utilisation d'execution autorisee.
- `infrastructure`: adaptation REST Jira, adaptateur MCP Server, mapping des erreurs, retries, timeouts et credentials.
- `ai/copilot/mcp/`: descriptions techniques de serveurs MCP, configuration et allowlists hors du code source.
- `integration/jira/`: documentation de mapping, schemas Jira et configurations non secretes.

## 3. Perimetres fonctionnels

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

- `.github/copilot-instructions.md`, `.github/agents/` et `.github/prompts/`:
  instructions, agents et prompts reconnus par GitHub Copilot.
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

1. Stabiliser Maven et les profiles.
2. Definir les packages, ports et evenements communs.
3. Implementer le domaine puis les cas d'utilisation de LogService.
4. Ajouter les adaptateurs REST, PostgreSQL, collecte et publisher Jira.
5. Implementer le socle RAG avec retrieval et garde-fous.
6. Ajouter le MCP Server avec allowlist, audit et outils a privileges minimaux.
7. Prevoir le point d'extension AnalyzerEmail sans implementer le traitement des emails.
8. Developper l'interface Vue 3.
9. Dockeriser et preparer Render.
10. Executer les tests, evaluations RAG, revue architecture et runbooks.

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
