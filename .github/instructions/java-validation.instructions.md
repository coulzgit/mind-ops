---
description: "Validation des changements Java"
applyTo: "**/*.{java,xml}"
---

# Java et Maven

- Cibler Java 21 et préférer le Maven Wrapper du dépôt.
- Choisir des noms de types, méthodes et variables explicites, cohérents avec
  les conventions Java et le vocabulaire du domaine.
- Écrire du code lisible : méthodes courtes centrées sur une intention, niveaux
  d'abstraction cohérents et logique simple à suivre. Extraire une méthode
  seulement si son nom clarifie l'intention ou permet la réutilisation.
- Appliquer KISS : préférer la solution correcte la plus simple, sans
  indirection ou configuration superflue.
- Appliquer DRY aux règles et comportements réellement identiques ; ne pas
  fusionner des concepts distincts ni créer d'abstraction prématurée.
- Appliquer YAGNI : ne pas implémenter des besoins hypothétiques ou des points
  d'extension sans exigence présente.
- Appliquer SOLID de façon pragmatique : responsabilités cohérentes, extensions
  localisées, contrats substituables, interfaces ciblées et dépendances vers
  des abstractions lorsque cela améliore concrètement le code.
- Écrire des commentaires rares et utiles pour expliquer le pourquoi d'une
  décision ou d'une contrainte non évidente, pas pour paraphraser le code.
- Ajouter des tests ciblés pour les changements applicatifs et adapter les
  tests d'infrastructure aux ports externes concernés.
- Sous Windows, commencer par `.\mvnw.cmd test-compile`; sous Unix, utiliser
  `./mvnw test-compile`, puis lancer le test Maven le plus étroit qui couvre
  le changement.
- Ne masquer aucun échec, test ignoré ou dépendance indisponible ; consigner la
  limite exacte de la validation.
