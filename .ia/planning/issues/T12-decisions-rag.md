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
Dérogation approuvée le 2026-12-09 : les décisions du POC sont approuvées provisoirement et T13 peut commencer avec ses autres prérequis satisfaits. Le choix Ollama a été remplacé par Gemini cloud, avec budget de 0 € et données strictement synthétiques uniquement, selon l'[ADR](../../../docs/architecture/modele-adr-decisions-rag-t12-t13.md). Les essais réels Gemini et pgvector, les versions et la dimension effective des embeddings sont à vérifier pendant T13 sur des données synthétiques et une base locale dédiée ; consigner aussi un essai de génération. Aucun appel cloud avant vérification de l'éligibilité gratuite et des conditions applicables au compte. T12 reste ouverte jusqu'à l'examen des preuves et l'approbation finale du responsable. T14 reste conditionnée à T12 finalisée et à ses propres prérequis.

## Livrables
Décision d'architecture versionnée, contrats envisagés et configuration non secrète.

## Critères d'acceptation
- [ ] Chaque choix et son alternative sont documentés avec les conséquences et limites.
- [ ] Les sources, droits d'accès, stockage et flux vers les fournisseurs sont approuvés explicitement.
- [ ] Les versions compatibles Spring Boot/Spring AI et les responsabilités des composants Java sont vérifiées avant d'être retenues.
