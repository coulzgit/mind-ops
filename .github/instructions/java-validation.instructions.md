---
description: "Validation des changements Java"
applyTo: "**/*.{java,xml}"
---

# Java et Maven

- Cibler Java 21 et préférer le Maven Wrapper du dépôt.
- Ajouter des tests ciblés pour les changements applicatifs et adapter les
  tests d'infrastructure aux ports externes concernés.
- Sous Windows, commencer par `.\mvnw.cmd test-compile`; sous Unix, utiliser
  `./mvnw test-compile`, puis lancer le test Maven le plus étroit qui couvre
  le changement.
- Ne masquer aucun échec, test ignoré ou dépendance indisponible ; consigner la
  limite exacte de la validation.
