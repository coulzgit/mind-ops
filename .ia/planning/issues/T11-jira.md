# T11 — Publier une proposition dans Jira

## Objectif
Implémenter un adaptateur Jira du port sortant `BacklogTicketPublisherPort`,
indépendant du domaine, pour publier une proposition de ticket traçable.

## Inclus
- Création et consultation de tickets dans un projet Jira autorisé, mapping du
  type de ticket et des champs validés, et conservation durable de la référence
  externe associée à l'événement.
- Configuration externe de l'instance, du projet, de l'authentification, des
  permissions minimales et des délais ; secrets absents du code, des exemples
  et des logs.
- Publication des seuls champs explicitement approuvés et expurgés ; aucune
  preuve brute ni donnée sensible par défaut. Les contenus entrants sont traités
  comme non fiables.
- Gestion explicite des erreurs, refus d'accès, timeouts et résultats incertains ;
  déduplication et réconciliation conformément à la politique ci-dessous.
- Tests de contrat avec un serveur simulé ; aucun appel Jira réel en tests.

## Politique de publication et de déduplication
- La publication automatique concerne uniquement les événements de sévérité
  `HIGH` ou `CRITICAL`, dans le cadre d'une politique préalablement approuvée
  et des autorisations nécessaires. Aucune approbation humaine individuelle
  n'est imposée par défaut pour cette création.
- Au plus un ticket par événement dans le périmètre Jira configuré. Les
  répétitions, demandes concurrentes et reprises après redémarrage respectent
  cette règle ; une référence existante est retournée au lieu de recréer.
- Après un résultat incertain, notamment un timeout après envoi, réconcilier
  l'état avant toute nouvelle création. Si le résultat ne peut être établi,
  conserver et signaler l'état incertain sans recréer automatiquement. Une
  recherche distante susceptible d'être retardée ne prouve pas l'absence de ticket.
- Prévoir une coordination et une persistance adaptées à cet invariant ; ne pas
  supposer que l'API Jira fournit à elle seule une création idempotente.

## Exclus
Activation et orchestration automatiques, interface de validation humaine,
transitions ou modifications sensibles, secrets versionnés et appels réels en
tests. L'activation et l'orchestration relèvent d'une tâche distincte.

## Prérequis
T07 ; avant implémentation, confirmer Jira Cloud ou Data Center, l'instance, le
projet, le type de ticket, les champs autorisés et leur expurgation, la méthode
d'authentification, les permissions et la politique d'activation. Ne pas
recueillir de secrets dans la fiche.

## Livrables
Adaptateur, configuration et exemples non secrets, documentation du mapping et
des limites, traçabilité des publications, gestion de la réconciliation et tests
contractuels.

## Critères d'acceptation
- [ ] Le serveur simulé reçoit uniquement les champs validés et expurgés ; la
  référence retournée est conservée durablement avec l'identifiant de l'événement
  et restituée après redémarrage.
- [ ] Les tests couvrent les autorisations et la politique de publication, les
  sévérités éligibles et non éligibles, et le refus explicite d'une publication
  non autorisée.
- [ ] Les tests couvrent les erreurs, accès refusés, timeouts et réponses
  invalides sans succès simulé ni exposition de secrets ou de données sensibles.
- [ ] Les tests couvrent les répétitions, appels concurrents et redémarrages :
  aucun second ticket n'est créé pour le même événement dans le périmètre cible.
- [ ] Après un résultat incertain, les tests couvrent une réconciliation
  concluante ainsi qu'une réconciliation non concluante qui bloque la création
  et rend l'état incertain visible.
- [ ] Aucun appel Jira réel en tests ni aucune transition ou modification sensible
  n'est effectué.
