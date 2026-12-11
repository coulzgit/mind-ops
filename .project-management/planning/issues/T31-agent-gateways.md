# T31 — Definir les gateways de modeles et d'outils

## Objectif
Isoler l'acces aux modeles et outils derriere des ports et rendre la
classification des donnees executable et fail-closed.

## Inclus
- Definir `ModelGateway` et `ToolGateway` et leurs contrats d'erreur, timeouts
  et evidence.
- Router les classifications selon ADR-001 : Confidential local uniquement,
  Internal vers cloud seulement apres masquage et accord contractuel, Public ou
  Synthetic selon la route approuvee.
- Imposer allowlists, permissions minimales et audit des appels d'outils.
- Ajouter un test prouvant qu'aucune donnee Confidential ne sort vers un
  adaptateur cloud, y compris apres un echec local.
- Traiter les integrations RAG deja presentes comme des precedents limites a
  cette capacite, pas comme le `ModelGateway` de l'equipe d'agents.
- Reutiliser les composants MCP livres par T18/T19 seulement si leurs contrats,
  permissions et allowlists couvrent le besoin ; ne pas creer un chemin
  parallele ni contourner les cas d'utilisation autorises.

## Etat des composants existants
- `rag-service` declare les starters Ollama, Gemini et Gemini Embedding
  (`rag-service/pom.xml`). Le test opt-in `OllamaLocalIntegrationTest` exerce
  des embeddings Ollama locaux avec un modele deja installe.
- Pour l'indexation RAG, `GeminiEmbeddingAdapter` adapte le modele d'embedding
  Google au port RAG `EmbeddingPort`, si le bean du modele est disponible et
  que l'indexation est active. Les tests d'appels reels Gemini sont opt-in.
- Ces elements prouvent uniquement des integrations ou essais propres au
  RAG. Ils ne selectionnent ni fournisseur, ni modele, ni materiel pour les
  agents, et ne prouvent pas le routage fail-closed exige par cette tache.
- T18 et T19 decrivent le futur socle et les outils MCP ; aucun serveur,
  adaptateur MCP ni configuration d'outils n'est actuellement implemente.
  `JiraGateway` reste un detail d'infrastructure de LogService, pas un
  `ToolGateway` generique.

## Exclus
Choix ou activation d'un fournisseur cloud/local, secrets de production,
appel cloud reel, outil destructif et acces direct aux bases.

## Prerequis
T30 ; politique de masquage et conditions contractuelles approuvees avant
d'activer une route cloud pour des donnees Internal.

## Livrables
Ports, routeur de classification, adaptateurs factices/isolables, audit
redige et tests de non-divulgation.

## Criteres d'acceptation
- [ ] Classification absente ou invalide traite la tache comme Confidential.
- [ ] Les donnees derivees utilisent la classification la plus stricte de
  toutes leurs sources.
- [ ] Un appel Confidential ne sollicite jamais le cloud ; le fallback cloud
  est refuse meme si l'adaptateur local echoue.
- [ ] Une route cloud Internal est impossible sans masquage et autorisation
  explicite ; les decisions de routage sont testees avec des doubles.
- [ ] Les outils hors allowlist ou sans permission sont refuses et l'audit ne
  divulgue ni secret ni contenu sensible.
- [ ] Aucun appel externe reel n'est requis pour les tests.

## Decisions encore ouvertes
Pour l'equipe d'agents, restent a decider : modeles et fournisseur(s), execution
locale, materiel, conditions contractuelles de routage cloud et adaptateurs
concrets de `ModelGateway`. Pour `ToolGateway`, restent a decider son contrat,
son transport et ses adaptateurs ; MCP est une option a evaluer avec T18/T19,
pas une implementation existante ni une equivalence imposee. Aucun choix RAG
existant ne vaut approbation pour ces decisions.
