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

`ArchitectureTest`, dans `core-service`, importe les classes de production des
deux racines et contrôle ces règles avec ArchUnit, y compris l'implémentation
d'un port entrant par chaque cas d'utilisation de `log-service`, le suffixe
des ports sortants, l'absence de contrôleurs et de packages fonctionnels dans
`core-service` et l'absence de dépendance de `log-service` vers celui-ci.
Les règles de couches acceptent l'absence de packages ; des fixtures de test
prouvent que les dépendances interdites échouent et que les dépendances
autorisées passent. Les fixtures ne sont pas incluses dans l'analyse de
production.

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
