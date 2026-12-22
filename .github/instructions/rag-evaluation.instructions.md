---
description: "Sécurité et reproductibilité des évaluations RAG"
applyTo: "rag-service/src/test/java/com/mindops/ragservice/evaluation/**/*.java,ai/rag/eval/**"
---

# Évaluation RAG

- Utiliser uniquement des fixtures synthétiques approuvées et versionnées.
- Vérifier permissions, Recall@5, citations, refus et divulgations.
- Faire échouer l'évaluation dès qu'un seuil approuvé n'est pas atteint.
- Garder les appels cloud opt-in, les secrets hors Git et interdire les données
  de production.
- Distinguer les doubles déterministes d'une exécution réelle et conserver un
  rapport reproductible avec versions et paramètres.
- Ne pas déclarer T17 ou une qualité production validée sans exécution réelle
  autorisée et revue humaine des divulgations.
