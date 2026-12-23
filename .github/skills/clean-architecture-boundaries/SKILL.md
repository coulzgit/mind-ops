---
name: clean-architecture-boundaries
description: Contrôler les frontières Clean Architecture et DDD lors de changements Java ou de revues d'architecture.
argument-hint: "[module, fichier ou PR à examiner]"
user-invocable: true
---

# Frontières Clean Architecture

Utiliser pour placer, modifier ou examiner des composants Java. Lire
`AGENTS.md`, le plan, la fiche T03 et `docs/architecture/frontieres.md` ;
identifier le module, la couche et les contrats réellement présents.

1. Garder le domaine indépendant de Spring, JPA, HTTP, SDK et fournisseurs.
   L'application dépend du domaine et de ports ; les adaptateurs, DTO et
   configurations restent à l'extérieur et les mappings aux frontières.
2. Réserver `core-service` au démarrage, à l'assemblage et aux configurations
   globales ; placer la présentation et les cas d'utilisation dans leur module
   fonctionnel. Signaler les écarts préexistants sans les déplacer hors tâche.
3. Garder Jira, MCP et GenAI derrière des ports et conserver AnalyzerEmail
   comme extension indépendante, sans implémentation anticipée.
4. Examiner `core-service/src/test/java/com/logops/coreservice/architecture/ArchitectureTest.java`
   et les règles existantes avant de les utiliser : leur import actuel vise
   `com.logops.coreservice` et `com.logops.logservice`, pas nécessairement
   tous les packages RAG. Une réussite ne démontre que leur périmètre effectif.
5. Exécuter les vérifications ciblées adaptées à la modification et, lorsque
   justifié, compléter les règles et leurs tests de violation et de cas permis.
   Signaler les frontières non couvertes et les résultats réels.
