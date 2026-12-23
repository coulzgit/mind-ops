---
name: java-maven-validation
description: Choisir et exécuter les validations Java 21 et Maven adaptées aux modules et changements du dépôt.
argument-hint: "[module ou fichiers modifiés]"
user-invocable: true
---

# Validation Java et Maven

Utiliser pour sélectionner ou exécuter des vérifications backend. Lire
`AGENTS.md`, le `README.md`, les POM concernés et les tests existants avant
de choisir les commandes. Vérifier Java 21 et utiliser le Maven Wrapper.

1. Déterminer les modules touchés, les prérequis du réacteur et les tests de
   comportement, d'erreur, d'architecture et d'adaptateur pertinents. Tester
   domaine et cas d'utilisation sans infrastructure ; isoler les services
   externes et ne pas utiliser de données ou de secrets réels.
2. Lancer le plus petit ensemble pertinent, puis élargir si nécessaire.
   Depuis la racine, le README documente notamment `.\mvnw.cmd test` sous
   Windows et `./mvnw test` sous Unix ; `-pl <module> -am` inclut les modules
   requis. Sélectionner des tests précis seulement après avoir vérifié leurs
   noms et les options Surefire du réacteur.
3. Distinguer `test-compile` de l'exécution des tests. Le profil Maven `int`
   lance les tests Failsafe pendant `verify` : `test` seul ne les exécute pas.
   Les tests conditionnels ignorés et les doubles ne prouvent pas le
   fonctionnement des services réels.
4. Consigner chaque commande exacte, son résultat et les tests ignorés, échecs
   et blocages. Ne pas présenter une compilation ou un test non lancé comme
   une validation complète.
