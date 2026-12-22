---
description: "Convention de nommage des ports applicatifs RAG"
applyTo: "rag-service/src/main/java/com/mindops/ragservice/application/port/**/*.java"
---

# Ports RAG

- Toute interface déclarée dans ce package, y compris `in` et `out`, se termine
  par le suffixe `Port`.
- Aligner le nom de l'interface avec celui du fichier et mettre à jour imports,
  implémentations, injections et tests lors d'un renommage.
- Ne jamais produire de double suffixe tel que `SearchPortPort`.
- Ne placer ici que des contrats applicatifs : ni adaptateur, DTO HTTP,
  entité de persistance, configuration ni classe concrète.
