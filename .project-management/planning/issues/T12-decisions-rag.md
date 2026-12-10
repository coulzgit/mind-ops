# T12 — Valider les choix du socle RAG

## Objectif
Lever les décisions bloquantes avant de connecter indexation et génération.

## Inclus
Proposer les sources autorisées, modèle d'embeddings, stockage vectoriel, fournisseur de génération, responsabilités des composants Java et politique d'accès.

## Exclus
Implémentation, achat de services et ingestion de données réelles.

## Prérequis
T03 ; obtenir l'approbation du responsable sur les choix, coûts et données autorisées.

## Coordination avec T13
Dérogation approuvée le 2026-12-09 : les décisions du POC sont approuvées provisoirement et T13 peut commencer avec ses autres prérequis satisfaits. Le choix Ollama a été remplacé par Gemini cloud, avec budget de 0 € et données strictement synthétiques uniquement, selon l'[ADR](../../../docs/architecture/modele-adr-decisions-rag-t12-t13.md).

## Clôture
**Approuvée définitivement le 2026-12-10** par l'utilisateur responsable du POC, en conversation, après examen des essais réels sur données synthétiques consignés dans l'ADR et la [PR #41](https://github.com/coulzgit/mind-ops/pull/41) : génération `gemini-flash-latest`, embeddings `gemini-embedding-001` de dimension effective 768, stockage et recherche de ces vecteurs dans pgvector 0.8.1 local, avec Java 21, Spring Boot 4.1.1 et Spring AI 2.0.3. L'approbation ne couvre ni la qualité RAG (T17) ni la production. T14 reste conditionnée à ses propres prérequis, dont T13.

## Livrables
Décision d'architecture versionnée, contrats envisagés et configuration non secrète.

## Critères d'acceptation
- [x] Chaque choix et son alternative sont documentés avec les conséquences et limites.
- [x] Les sources, droits d'accès, stockage et flux vers les fournisseurs sont approuvés explicitement.
- [x] Les versions compatibles Spring Boot/Spring AI et les responsabilités des composants Java sont vérifiées avant d'être retenues.
