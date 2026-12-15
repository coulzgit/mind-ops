# Sécurité des systèmes IA agentiques autonomes

**Source :** [Microsoft Learn — Sécurité des systèmes agentiques (Zero Trust / Secure Future Initiative)](https://learn.microsoft.com/fr-fr/security/zero-trust/sfi/secure-agentic-systems)

---

## 1. Vue d'ensemble et principe fondamental

À mesure que les agents IA gagnent en autonomie (planification multi-étapes, appel d'outils, accès aux données, exécution d'actions avec une intervention humaine réduite), l'impact potentiel d'un désalignement, d'une injection malveillante ou d'une compromission augmente fortement.

L'approche recommandée repose sur la **défense en profondeur (Zero Trust)** :
- **Supposer la défaillance (*Assume Breach / Failure*)** : partir du principe que chaque couche (y compris le modèle LLM lui-même) peut être contournée ou faillir.
- **Contenir le rayon d'explosion (*Blast Radius*)** : concevoir l'architecture de sorte qu'aucune défaillance isolée n'entraîne de dommage critique ou irréversible.

---

## 2. Les 4 couches de contrôles d'atténuation

### Couche 1 : Modèle *(raisonnement et alignement)*
* **Sélection intentionnelle** : choisir un modèle dont les capacités et le niveau de sécurité correspondent au profil de risque et d'autonomie de l'agent.
* **Alignement des capacités (principe d'adéquation)** : éviter d'utiliser des modèles surdimensionnés lorsqu'un modèle plus spécialisé ou restreint suffit, afin de limiter la surface d'attaque et les comportements imprévus.
* **Sécurité de la chaîne d'approvisionnement** : traiter les modèles comme des dépendances logicielles critiques (suivi des versions, validation avant mise à jour, provenance vérifiée).
* **Évaluation continue et *Red Teaming*** : tester régulièrement la résistance face aux injections de prompts (directes et indirectes), au détournement d'objectif et à l'invocation d'outils non sécurisés.

### Couche 2 : Système de sécurité *(interception et contrôle à l'exécution)*
* **Filtrage des entrées et sorties** : inspecter les prompts, données récupérées (ex. RAG, emails, logs) et réponses générées pour bloquer les contenus malveillants, les injections indirectes et les fuites de secrets/PII.
* **Garde-fous d'exécution (*Runtime Guardrails*)** : vérifier en temps réel que l'agent reste aligné sur sa tâche autorisée et bloquer tout appel d'outil hors périmètre ou à haut risque.
* **Journalisation et observabilité** : tracer de manière immuable et corrélée les décisions, appels d'outils, paramètres et résultats pour faciliter l'audit et la réponse à incident.
* **Détection d'anomalies** : identifier les schémas suspects (tentatives répétées de contournement, appels inhabituels, dérive comportementale).

### Couche 3 : Application *(architecture et contrôles déterministes)*
* **Isolation en microservices / agents spécialisés** : découper les agents par responsabilité avec des droits cloisonnés et un accès strictement limité aux outils nécessaires.
* **Schémas d'action explicites** : définir formellement les outils et actions autorisés (contrats d'entrée/sortie typés, niveau de risque, contraintes métier et audit).
* **Boucle humaine déterministe (*Human-in-the-Loop* — HITL)** : imposer une validation humaine obligatoire avant toute action sensible ou irréversible via le code d'orchestration déterministe — jamais sur la seule initiative du modèle.
* **Identité dédiée et moindre privilège** : appliquer le refus par défaut (*deny by default*), attribuer à chaque agent une identité propre et vérifiable, et restreindre les permissions via RBAC/ABAC.
* **Renforcement par prompt système** : utiliser les instructions système pour cadrer le rôle et les limites de l'agent, en complément (et jamais en remplacement) des contrôles techniques déterministes.

### Couche 4 : Positionnement *(transparence et expérience utilisateur)*
* **Divulgation claire** : informer explicitement l'utilisateur qu'il interagit avec un système agentique autonome.
* **Transparence sur les limites** : communiquer clairement les capacités, incertitudes et limites de l'agent afin d'éviter une confiance excessive.
* **Visibilité et contrôle des actions (UX sûre)** : rendre lisibles les actions envisagées, les demandes d'approbation et les résultats produits, tout en offrant des mécanismes accessibles et protégés d'interruption ou de revue.

---

## 3. Synthèse des bonnes pratiques clés

| Couche | Objectif principal | Mécanismes déterministes clés |
| :--- | :--- | :--- |
| **Modèle** | Réduire le risque intrinsèque de raisonnement | Sélection adaptée, versioning, *red teaming* continu |
| **Système de sécurité** | Intercepter les menaces à l'exécution | Filtrage I/O, *guardrails* runtime, audit & détection d'anomalies |
| **Application** | Encadrer strictement ce que l'agent *peut* faire | Moindre privilège, identité dédiée, schémas d'outils, HITL code |
| **Positionnement** | Garantir la maîtrise humaine et la confiance | Transparence IA, visibilité des actions, mécanismes d'arrêt/revue |

---

## 4. Application directe au contexte Mind Ops

Correspondance établie le 2026-12-15 à partir de `plan.md`, de l'ADR-001 et des sources du dépôt (recherche ciblée, pas une revue exhaustive). **Prévu** = décrit dans le plan ou l'ADR ; **Présent** = vérifié dans le code. Un élément prévu n'est pas un élément opérationnel : les modules `orchestrator-service`, `agent-sdk` et les rôles agents n'existent pas encore.

### Principe Zero Trust

| Principe | Prise en compte | Statut |
| :--- | :--- | :--- |
| Supposer la défaillance | Règles imposées par le code et les passerelles, pas par les prompts (`copilot-instructions.md`) | Prévu |
| Contenir le rayon d'explosion | Pas d'appel direct entre agents ; seul l'orchestrateur les invoque ; budget, délai et 3 tentatives max puis escalade humaine (ADR-001) | Prévu |

### Correspondance par couche

| Couche | Contrôle | Prise en compte dans Mind Ops | Statut |
| :--- | :--- | :--- | :--- |
| Modèle | Évaluation et red teaming | Évaluation RAG versionnée sous `ai/rag/eval/` avec cas d'injection de prompt ; pas de red teaming continu | Partiel |
| Modèle | Chaîne d'approvisionnement | Contrats versionnés (ADR-001) ; l'alias `gemini-flash-latest` du test live n'est pas figé ; aucune politique de validation des mises à jour de modèle | Écart |
| Modèle | Sélection intentionnelle | Fournisseur et modèle local laissés ouverts | Prévu |
| Système | Filtrage entrées/sorties | Contenus externes traités comme non fiables ; garde-fous, redaction et mode no-answer du RAG ; redaction obligatoire avant publication Jira ; pas de filtre générique | Partiel |
| Système | Garde-fous d'exécution | Allowlists d'outils MCP, timeouts, validation des entrées (plan) ; passerelles modèles/outils (ADR-001) | Prévu |
| Système | Journalisation | Audit des appels MCP et de l'orchestrateur ; aucun audit immuable et corrélé trouvé dans le code | Prévu |
| Système | Détection d'anomalies | Non mentionnée dans le plan | Écart |
| Application | Isolation et schémas d'action | Clean Architecture, ports, contrats `TaskEnvelope` / `AgentResult` typés | Prévu |
| Application | Humain dans la boucle | Validations humaines plan, merge et production ; transitions Jira sensibles validées par un humain | Prévu |
| Application | Classification et cloud | Classification absente = confidentielle ; données confidentielles jamais envoyées au cloud, y compris en repli ; recherche cloud désactivée par défaut dans `rag-service` | Présent (RAG) |
| Application | Identité dédiée, moindre privilège | Identité et permissions par appel MCP (plan) ; pas d'identité propre à chaque rôle agent | Partiel |
| Application | Prompt système | Complément des contrôles, jamais un remplacement | Prévu |
| Positionnement | Divulgation, limites, arrêt | Aucun élément dans le plan ni l'ADR | Écart |

### Écarts à traiter dans des tâches dédiées

1. **Positionnement** : divulgation du caractère agentique, limites annoncées, visibilité des actions envisagées, arrêt et revue côté dashboard.
2. **Identité par agent** : identité vérifiable et permissions RBAC/ABAC par rôle agent, refus par défaut.
3. **Audit immuable et corrélé** : définir le format, le stockage et la corrélation avant l'orchestrateur (T32).
4. **Red teaming et anomalies** : évaluations d'injection directe et indirecte rejouées en continu ; détection des contournements répétés.
5. **Chaîne d'approvisionnement des modèles** : figer les versions, valider avant mise à jour, tracer la provenance.

Ces écarts ne modifient pas le plan : ils sont signalés pour décision et planification.
