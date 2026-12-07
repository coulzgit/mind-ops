# Proposition de ticket d'incident

T07 introduit une proposition de ticket indépendante de Jira.

## Modèle

`IncidentTicketProposal` contient :

- l'identifiant stable de la proposition ;
- l'identifiant du log source ;
- un résumé ;
- une liste de preuves ;
- la sévérité ;
- une recommandation ;
- la famille d'incident ;
- le statut ;
- la date de création.

Les preuves sont copiées et le modèle garde les données nécessaires à la
traçabilité sans référencer Jira ou une base de données.

## Création

`IncidentTicketProposalFactory` transforme un `LogEvent` et son `LogAnalysis`
en proposition. Une proposition n'est créée que pour une sévérité `HIGH` ou
`CRITICAL`.

## Publication

`BacklogTicketPublisherPort` est le port applicatif de publication. La couche
application vérifie d'abord si une publication existe déjà pour l'événement,
afin d'éviter une seconde proposition. Une implémentation réelle de Jira reste
hors périmètre T07.

Une erreur de publication est remontée par `TicketPublicationException`.
La proposition reste une proposition : elle ne déclenche aucune transition
Jira, aucune modification de production et aucune validation humaine implicite.

T11 fournit un adaptateur Jira Cloud non activé automatiquement. Sa configuration,
son mapping limité aux textes prédéfinis et sa politique de réconciliation sont
décrits dans [la documentation Jira](../../integration/jira/README.md).
