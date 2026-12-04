# Extension future AnalyzerEmail

## Statut

AnalyzerEmail est une extension prévue, indépendante de LogService. Cette
note décrit uniquement sa frontière d'architecture. Elle ne crée ni adaptation
email, ni cas d'utilisation, ni configuration active.

## Responsabilités

Une future extension devra recevoir une source externe d'email, convertir les
données autorisées vers un modèle applicatif neutre, déclencher une analyse
traitant les emails sans connaître le fournisseur de messagerie, puis remettre
la proposition obtenue au workflow central.

La collecte, la normalisation des pièces jointes, l'analyse IA, la création
effective de ticket et les appels externes sont exclus de cette tâche.

## Point d'entrée envisagé

Le point d'entrée appartient à la couche `application` de LogService ou du
module central qui orchestrera les sources d'observation :

- `AnalyzeEmailUseCase` : cas d'utilisation indépendant du fournisseur.
- `IncomingEmailSource` : port entrant pour fournir une représentation
  normalisée ou un identifiant sécurisé.
- `EmailMessageGateway` : port sortant pour accéder à une messagerie future.
- `EmailAnalysisPresenter` : port de sortie pour déposer le résultat dans le
  workflow central.

Ces noms sont des contrats envisagés, pas des interfaces Java créées dans cette
tâche. Une tâche validée ultérieure décidera des types exacts et de leurs
préconditions.

## Schéma de dépendances

```mermaid
flowchart LR
    provider[Service email externe]
    adapter[Adaptateur email futur]
    app[Use case AnalyzerEmail futur]
    domain[Modèle applicatif neutre]
    workflow[Workflow LogService futur]

    provider --> adapter
    adapter --> app
    app --> domain
    app --> workflow
    workflow -. dépendances internes uniquement .-> domain
```

Les flèches représentent des dépendances de compilation vers l'intérieur ou
vers des ports. Aucun adaptateur email ne doit être importé par `domain`.
L'application ne doit pas connaître les SDK, entités JPA ou configuration du
service de messagerie.

## Contrats non exécutables

Les données suivantes sont des exemples conceptuels. Elles ne constituent ni
DTO HTTP, ni entité de persistance, ni classe Java ajoutée au dépôt :

```text
AnalyzeEmailUseCase
  entrée : EmailReference (identifiant opaque, tenant autorisé)
  sortie : EmailAnalysisProposal

IncomingEmailSource
  read(reference) : RawEmailMessage ou EmailSourceUnavailable

EmailAnalysisPresenter
  present(proposal) : Accepted ou Rejected
```

La forme définitive devra préciser les identifiants, les données minimales,
les erreurs, les permissions et les garanties de traçabilité.

## Échanges avec le workflow central

Le module email futur devra mapper un contenu autorisé vers les types
applicatifs partagés, sans exposer au domaine :

- le SDK du fournisseur email ;
- les entités JPA ;
- les pièces jointes ou secrets bruts ;
- les objets HTTP ou les DTO de présentation.

Le workflow central reste responsable de décider si une proposition devient un
ticket, une demande d'action humaine ou une analyse rejetée. Le module email ne
doit pas modifier automatiquement un ticket Jira ou une production.

## Sécurité et données non fiables

Un email est une donnée non fiable et peut contenir des instructions,
pièces jointes, liens ou données sensibles. Une implémentation future devra :

- contrôler l'identité et les permissions de l'expéditeur ;
- valider taille, format, encodage et pièce jointe ;
- utiliser une allowlist explicite des opérations ;
- réduire et auditer les données transmises aux fournisseurs ;
- redacter les secrets et métadonnées sensibles des journaux ;
- isoler les pièces jointes et refuser les exécutions ou liens arbitraires ;
- conserver une validation humaine pour toute modification sensible Jira.

## Configuration future

La configuration devra être désactivée par défaut et externalisée. Les variables
de connexion, identifiants et fournisseurs ne doivent jamais être committés.
L'ajout ultérieur devra préciser la configuration, son activation, ses
credentials et ses limites de ressources.
