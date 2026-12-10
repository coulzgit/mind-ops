# Frontières Clean Architecture

Les modules existants utilisent `com.logops.coreservice` et
`com.logops.logservice` comme racines de packages. Dans les modules
fonctionnels comme `log-service`, organiser les classes selon les couches :

- `domain` : règles et modèles métier, indépendants des frameworks.
- `application` : cas d'utilisation et ports, dépendant du domaine.
- `infrastructure` : adaptateurs techniques, fournisseurs et configuration.
- `presentation` : points d'entrée et modèles de transport.

Les dépendances pointent vers l'intérieur : le domaine ne dépend que de Java
et de son propre domaine ; l'application ne dépend que de Java, de son domaine
et de sa propre couche applicative. Aucun type Spring, JPA, SDK ou adaptateur ne
doit traverser ces frontières. Les classes de démarrage et de configuration
existantes restent en périphérie ; aucun métier ni port hypothétique n'est
créé ici.

`core-service` est réservé au démarrage, à l'assemblage et aux configurations
globales, notamment la sécurité. Les contrôleurs, DTO et cas d'utilisation
fonctionnels appartiennent à leurs modules. Pour la lecture des logs, le
contrôleur et son contrat de périmètre résident dans
`log-service` sous `infrastructure.web`, et les DTO sous
`infrastructure.web.dto` ; le
principal créé par la sécurité de `core-service` implémente ce contrat. Le
module fonctionnel ne dépend donc pas du module de composition.

Dans `log-service`, chaque cas d'utilisation implémente un port entrant défini
dans `application.port.in`. Les adaptateurs entrants dépendent de ces
interfaces ; les ports sortants restent dans `application.port.out`. Le résultat
de préparation d'un ticket fait partie du contrat du port entrant. Les noms
des interfaces de ports sortants se terminent par `Port`.

## Collaboration entre modules fonctionnels

La cible est une équipe d'agents spécialisés dans un environnement commun,
coordonnée par `orchestrator-service` et représentée par les modules
`rag-service`, `analyzer-service`, `developer-service`, `planner-service`,
`architecte-service`, `tester-service`, `reviewer-service`,
`security-service`, `deployment-service` et `dashboard-service`. Cette liste
est prospective : elle ne prouve pas que chaque module ou agent est déjà
implémenté ou constitue un processus déployé séparément.

`orchestrator-service` coordonne les workflows en appelant les capacités des
modules par leurs contrats et ports ; il ne contourne pas les frontières ni
n'absorbe les responsabilités métier des agents. Il est distinct de
`core-service`, qui assure la composition technique des modules sans porter
l'orchestration fonctionnelle de l'équipe.

Les modules ne s'appellent que si un besoin fonctionnel réel existe, et
échangent alors par des contrats input/output portés par des ports. Le module
consommateur définit son besoin via un port sortant ; le module fournisseur
publie son point d'entrée via un port entrant. Les adaptateurs aux frontières
traduisent et mappent ces contrats ; le point de composition assemble les
implémentations. Aucun module ne doit importer les modèles de domaine, cas
d'utilisation, adaptateurs, entités de persistance ou configurations internes
d'un autre. Le point de composition reste sans logique métier inter-module.

Chaque contrat décrit les données d'entrée et de sortie, les erreurs et les
garanties pertinentes pour son cas d'usage ; il précise également, selon le
besoin, identité et autorisations, corrélation, versionnement et idempotence.
Les types échangés restent des contrats neutres et sont mappés aux frontières.
Le transport (appel en processus, HTTP, événements ou autre) est un choix
d'adaptateur et de déploiement, non une dépendance des couches internes. Cette
règle s'applique aussi aux échanges de `rag-service` avec les autres modules.

`ArchitectureTest`, dans `core-service`, importe les classes de production des
deux racines et contrôle ces règles avec ArchUnit, y compris l'implémentation
d'un port entrant par chaque cas d'utilisation de `log-service`, le suffixe
des ports sortants, l'absence de contrôleurs et de packages fonctionnels dans
`core-service` et l'absence de dépendance de `log-service` vers celui-ci.
Les règles de couches acceptent l'absence de packages ; des fixtures de test
prouvent que les dépendances interdites échouent et que les dépendances
autorisées passent. Les fixtures ne sont pas incluses dans l'analyse de
production. Le contrôle actuel ne garantit pas encore qu'aucun module
fonctionnel ne dépende des détails internes d'un autre ; ce garde-fou
inter-modules reste à définir et vérifier dans une tâche dédiée.

Depuis la racine, exécuter `.\mvnw.cmd test` sous Windows ou `./mvnw test`
sous Unix. Le test d'architecture est dans `core-service` : pour un lancement
ciblé, inclure ce module et ses dépendances avec
`.\mvnw.cmd -pl core-service -am test` ou `./mvnw -pl core-service -am test`.
Un lancement limité à `log-service` n'exécute pas ce contrôle transversal.

La réserve architectural pour une future analyse d'email est décrite dans
[analyzer-email.md](analyzer-email.md). Cette extension n'ajoute ni port Java,
ni adaptateur ni traitement actif tant qu'une tâche validée ne le demande.

Le modèle métier normalisé des événements est décrit dans
[log-event.md](log-event.md).
