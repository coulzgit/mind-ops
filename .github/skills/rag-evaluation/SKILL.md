---
name: rag-evaluation
description: Concevoir ou examiner une évaluation RAG de pertinence, permissions, citations et refus dans une tâche validée.
argument-hint: "[jeu, rapport ou exécution RAG à évaluer]"
disable-model-invocation: true
user-invocable: true
---

# Évaluation RAG

Utiliser pour une tâche validée de recherche, génération ou évaluation RAG.
Lire le plan, les fiches T12 à T17 et l'ADR RAG ; vérifier les prérequis,
les composants réellement présents et l'approbation des choix avant toute
implémentation. Ce skill n'autorise pas à anticiper T14 à T17.

1. Définir les objectifs et métriques de la tâche avec des exemples
   synthétiques, des résultats attendus et des droits explicites. Garder les
   jeux et résultats versionnables sous `ai/rag/eval/` sans données sensibles.
2. Couvrir les documents pertinents et non pertinents, les sources et fragments
   interdits, les questions hors contexte et les contenus malveillants.
   Vérifier que les permissions sont préservées avant toute divulgation.
3. Mesurer la pertinence selon les métriques et seuils approuvés ; vérifier
   des citations traçables vers les sources autorisées et le refus lorsque le
   contexte est insuffisant. Ne pas inventer de seuil de réussite.
4. Comparer les résultats aux références approuvées lors d'un changement de
   chunking, d'embedding, de retrieval ou de modèle ; rapporter versions,
   paramètres, limites, échecs et cas non exécutés. Les fixtures d'ingestion
   seules ne constituent pas une évaluation de modèle en production.
5. Privilégier les doubles déterministes pour les tests isolés. Tout appel
   réel exige autorisation, données et coûts approuvés ; pour Gemini, vérifier
   d'abord l'éligibilité gratuite et les conditions du compte conformément à
   T12. Aucun secret ou contenu non autorisé dans les résultats.
