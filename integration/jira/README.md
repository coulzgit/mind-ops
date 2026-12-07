# Adaptateur Jira Cloud

T11 fournit `JiraCloudPublisher` pour `BacklogTicketPublisherPort`. L'adaptateur
n'est ni déclaré comme bean, ni activé ou déclenché automatiquement : sa
composition et son activation relèvent d'une tâche ultérieure. Aucun appel Jira
réel n'est nécessaire aux tests.

## Configuration et mapping

Le futur point de composition peut appeler explicitement `JiraCloudFactory.create`
avec l'`Environment` Spring et les composants PostgreSQL. Il doit fournir depuis
une configuration externe :

- l'URL HTTPS de l'instance `*.atlassian.net`, la clé du projet et l'identifiant
  numérique du type de ticket ;
- les identifiants numériques de priorité Jira correspondant à `HIGH` et
  `CRITICAL`, et un timeout entre 1 ms et 2 minutes ;
- l'email et le jeton API d'un compte technique ayant uniquement les permissions
  nécessaires de création et de consultation dans le projet autorisé ;
- les éventuels champs texte personnalisés obligatoires, sous forme de valeurs
  statiques approuvées associées à des identifiants `customfield_<numéro>`.

La factory assemble le stockage JPA et le client HTTP ; le publisher reçoit
leurs abstractions et ne dépend pas directement du repository JPA.

Le constructeur `JiraCloudSettings` exige explicitement l'approbation de la
politique de publication, du mapping et de l'expurgation. Ces indicateurs ne
vérifient pas eux-mêmes les autorisations Jira : l'opérateur doit valider
l'instance, le projet, les permissions, les champs et la politique avant de
les fournir. Les champs obligatoires non textuels ne sont pas pris en charge :
leur présence nécessite une extension validée avant activation. La création
échoue explicitement si Jira refuse un champ requis.

La factory lit `mindops.jira.instance`, `project`, `issue-type-id`,
`high-priority-id`, `critical-priority-id`, `timeout` (durée ISO 8601),
`email`, `api-token` et la map `custom-fields` sous le préfixe `mindops.jira`.
Les trois propriétés `policy-approved`, `mapping-approved` et
`redaction-approved` doivent valoir explicitement `true` ; elles ne sont pas
activées par défaut. Les paramètres sensibles doivent venir d'une source
externe protégée, jamais d'un fichier versionné.

Le résumé et la recommandation sont des textes prédéfinis ; aucun résumé,
recommandation, preuve, message, stack trace ou autre texte libre de la
proposition n'est transmis. La sévérité est mappée sur la priorité configurée.
Un label technique aléatoire `mindops-<uuid>` permet la réconciliation sans
exposer l'identifiant du log. Les valeurs statiques des champs personnalisés
doivent elles aussi être validées et ne contenir aucun secret. Les identifiants
et jetons réels ne doivent jamais être versionnés ou journalisés.

## Déduplication et reprise

La migration Flyway `log-service/src/main/resources/db/migration/V3__ticket_publications.sql`
crée la table commune `log_ticket_publications`. La réservation est
unique par fournisseur, destination et événement. Pour Jira, le fournisseur
est `jira` et la destination est le nom d'hôte normalisé suivi de `/` et de la
clé du projet. Les autres adaptateurs devront définir une destination stable
et non ambiguë ainsi que leur propre logique de réconciliation ; la table
commune ne garantit pas les capacités de leurs API.

Tous les processus qui publient dans un même périmètre doivent partager cette
base PostgreSQL durable ; le `TicketPublicationJpaRepository` et le
gestionnaire de transaction JPA fournis doivent utiliser le même
`EntityManagerFactory`. La réservation et son label sont commis dans une
transaction indépendante **avant** l'appel HTTP ; un redémarrage ou un rollback externe ne
peut donc pas autoriser une seconde création. Seule la requête qui obtient la
réservation crée le ticket. La référence retournée est conservée. L'unicité ne
peut pas être garantie si l'état est perdu ou si un autre outil crée des tickets
hors de ce mécanisme.

Une réservation sans référence signifie que la création est incertaine, y
compris si l'arrêt a eu lieu avant l'envoi ou si Jira a refusé la requête.
L'adaptateur recherche le label dans le projet ; un résultat unique et complet
permet de conserver sa référence. Une absence de résultat, une recherche
incomplète, plusieurs résultats ou une erreur reste incertaine : aucune nouvelle
création automatique n'est autorisée. Une recherche peut être retardée, et la
visibilité du compte doit être vérifiée. Le traitement d'un état définitivement
indéterminé nécessite une procédure opérationnelle autorisée ; supprimer la
réservation ou relancer manuellement sans établir le résultat risque un doublon.

Lorsque la publication ou sa réconciliation est incertaine, le cas d'utilisation
enregistre `PUBLICATION_UNCERTAIN` sur la proposition existante. Une reprise
concluante la remet à `PUBLISHED` et renvoie la référence existante, sans créer
un nouveau ticket. Une panne de stockage reste une erreur explicite ; les détails
de la base ne sont pas exposés par le contrat de publication.

Les appels HTTP ont un délai et une taille de réponse bornés, ne suivent pas les
redirections et ne recopient pas les corps d'erreur dans les exceptions.
L'adaptateur n'effectue aucune transition ou modification sensible.
Avant activation, prévoir une admission concurrente bornée, des délais JDBC et
de verrouillage, ainsi que des tests de charge : les timeouts HTTP ne limitent
ni l'attente SQL ni le nombre global de requêtes simultanées.
