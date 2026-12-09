# Modèle d'ADR — Socle RAG et préparation de l'ingestion

## Statut et utilisation

**Statut : partiellement validé, décisions restantes à compléter et à approuver.** Ce modèle rassemble les
décisions de [T12](../../.ia/planning/issues/T12-decisions-rag.md) et les
décisions préalables à [T13](../../.ia/planning/issues/T13-ingestion-rag.md).
Il ne remplace pas l'ADR-012 existant et ne prouve ni l'approbation de tous
les choix, ni la réalisation des tâches.

- Responsable unique du POC : l'utilisateur demandeur, pour les décisions,
  la configuration et les ACL. Les rôles applicatifs ne désignent pas une personne.
- Approbation des propositions POC : le 2026-12-09, en conversation :
  « J'approve les propositions ci-dessus ». La validation finale de T12
  reste à recueillir après les vérifications, avec sa date et sa référence.
- Dérogation approuvée le 2026-12-09 en conversation : T13 peut commencer avec
  T12 approuvée provisoirement ; T12 reste ouverte jusqu'aux essais réels
  réalisés pendant T13 et à leur approbation finale.
- Périmètre approuvé : POC d'apprentissage local avec données synthétiques,
  stockage local et modèles locaux via Ollama ; aucun flux cloud pendant le POC.
- Hors périmètre : ingestion de données réelles, achat de services et
  implémentation dans le cadre de ce document. Le pipeline T13 exclut les
  embeddings, la recherche et la génération ; des essais techniques isolés
  sur données synthétiques sont néanmoins prévus pendant T13 pour vérifier T12.

## Contexte et objectif

Comprendre les étapes d'un RAG observable : préparation de documents,
embeddings, recherche de fragments autorisés, génération avec citations et
évaluation. Les tâches ultérieures restent conditionnées à leurs propres
prérequis. T12 dépend de T03 ; T13 peut commencer après l'approbation
provisoire de T12, de la liste des sources initiales et de la politique de
rédaction des données. La clôture de T12 reste conditionnée aux preuves
techniques et à l'approbation finale.

## Décisions T12 à instruire

Les décisions confirmées par l'utilisateur sont consignées dans la matrice ;
elles ne remplacent pas les vérifications techniques. Les points restant à
décider sont indiqués ci-dessous.

| Axe | Proposition et bénéfice | Alternative et compromis | Questions ouvertes |
|---|---|---|---|
| Sources | Documents synthétiques approuvés uniquement : faux runbooks, notes techniques et jeux de test multi-formats, sans données réelles ni données sensibles de production. | Documents internes ou de production : plus représentatifs, mais autorisations, confidentialité et expurgation plus complexes. | Créer les sources nominatives approuvées et valider les extracteurs ; tout connecteur réel exige une décision distincte. |
| Embeddings | Évaluer [EmbeddingGemma via Ollama](https://ollama.com/library/embeddinggemma) localement, derrière un port interchangeable. | Fournisseur cloud, par exemple `text-embedding-3-small` : nécessite approbation préalable des flux et coûts ; aucun modèle cloud retenu. | Vérifier versions, dimension, conditions d'utilisation, ressources et qualité en français avant sélection. |
| Stockage | PostgreSQL avec pgvector en local : réutilisation d'un composant connu. | Moteur vectoriel dédié : fonctionnalités et dimensionnement distincts, mais infrastructure supplémentaire. | Version de l'extension, capacités locales, migration et contrôle d'accès ; réévaluer si volume ou latence l'exigent. |
| Génération | Démarrer localement via Ollama derrière un port interchangeable ; [Qwen3 4B](https://ollama.com/library/qwen3:4b) est un candidat selon les ressources disponibles. | Fournisseur cloud : nécessite approbation préalable des flux et coûts ; aucun modèle cloud retenu. | Vérifier versions, licence ou conditions d'utilisation, ressources, limites de contexte et qualité des réponses et citations. |
| Architecture Java | Java 21 pour le module RAG, avec Spring AI dans les adaptateurs ; `core-service` reste dédié à l'assemblage. | Intégration directe des SDK dans les cas d'utilisation : moins d'indirection, mais dépendance aux fournisseurs et tests moins isolés. | Vérifier les versions retenues et les responsabilités des ports et adaptateurs. |
| Accès | Source unique des droits : configuration de confiance non secrète, versionnée et protégée, associée à `sourceUri` ou `documentId` ; refus par défaut et filtrage avant constitution du contexte. | Confiance dans les métadonnées des documents ou filtrage après génération : plus simple, mais ne protège pas les contenus interdits. | Autorité d'attribution des identités et mécanisme de révocation effective à définir. |

Le POC local prévoit **0 € de budget cloud et aucun flux cloud** ; ce montant
n'exclut pas les coûts matériels ou énergétiques locaux. Tout passage au cloud
nécessite une approbation explicite préalable du fournisseur, des données et
du budget. La région devra être alignée sur l'hébergement et la conformité
retenus ; la rétention devra être limitée au strict nécessaire, sans conservation
prolongée des prompts ou documents, selon des conditions vérifiées.

Un service cloud d'embeddings recevrait les fragments et les questions ; un
service de génération recevrait les questions et le contexte transmis. L'option
locale évite ces transferts intentionnels, mais conserve les risques de fuite
locale et les coûts matériels.

Les modèles proposés sont des **candidats**, non des choix finaux. Avant de les
retenir, vérifier leur disponibilité et leurs conditions d'utilisation, puis
comparer sur un jeu synthétique versionné la pertinence des fragments, la
qualité des réponses françaises, les citations et les refus hors contexte.
Consigner les versions, les paramètres, les ressources consommées et les
résultats ; une évaluation RAG complète ne fait pas partie de T13.

L'utilisateur a approuvé en conversation le 2026-12-09 l'utilisation de ces
candidats en local et leur téléchargement si nécessaire. Ce téléchargement
implique un accès externe distinct ; il n'autorise aucun envoi de données du
POC à un service cloud ni l'utilisation d'un fournisseur cloud.

Le choix du fournisseur d'embeddings et celui de génération sont indépendants.
Changer de modèle d'embeddings nécessite un index compatible distinct ou sa
reconstruction ; ne pas supposer que les vecteurs de modèles différents sont
interchangeables. Le basculement local vers cloud ne doit pas être silencieux
ni transmettre des données sans autorisation préalable.

Gmail, alertes, bases de données et API externes sont des extensions
envisageables, non incluses ni approuvées pour T13. L'intégration des emails
reste soumise au périmètre distinct et à une tâche validée pour AnalyzerEmail.

### Flux et frontières proposés

- Source synthétique approuvée → extraction et contrôle → fragments avec
  provenance et ACL → indexation ultérieure.
- Question et identité autorisée → recherche filtrée → contexte autorisé →
  génération avec citations ou refus explicite si le contexte est insuffisant.
- Domaine et application restent indépendants de Spring, des SDK, de
  PostgreSQL et d'Ollama ; les intégrations passent par des ports et adaptateurs.
  Java est retenu pour les cas d'utilisation ; les contrats d'intégration et
  les permissions restent explicites.
- Le module `rag-service` porte les cas d'utilisation et leurs ports ; ses
  adaptateurs d'infrastructure intègrent Ollama et pgvector. `core-service`
  se limite au démarrage et à l'assemblage. Ces responsabilités sont une cible,
  pas une preuve d'implémentation.
- Pour chaque flux, consigner le destinataire, les données transmises, les
  droits, la durée de conservation et l'approbation : **à compléter**.

## Décisions préalables à T13

### Sources et formats

Périmètre validé : uniquement des documents synthétiques approuvés, tels que
faux runbooks, notes techniques et jeux de test multi-formats, sans données
réelles ni données sensibles de production. Les sources sont envisagées sous
`ai/rag/sources/` et déclarées dans une configuration de confiance non secrète.

| Format | Statut du périmètre | Points à valider avant support |
|---|---|---|
| Markdown (`md`) | Inclus dans le périmètre validé. | Encodage, chemins, taille et limites du découpage. |
| PDF (`pdf`) | Inclus dans le périmètre validé. | Extraction, fichiers chiffrés ou malformés, limites de pages et de ressources. |
| DOCX (`docx`) | Inclus dans le périmètre validé. | Choix d'extracteurs, fichiers malformés, contenu embarqué et limites de ressources. |
| XML (`xml`) | Inclus dans le périmètre validé. | Désactivation des entités externes et accès réseau, limites de profondeur et de taille. |
| CSV (`csv`) | Inclus dans le périmètre validé. | Encodage, séparateurs, taille et sensibilité des cellules ou métadonnées. |
| YAML (`yml`) | Inclus dans le périmètre validé. | Encodage, analyse sûre, limites de profondeur, d'alias et de taille. |

**Liste initiale approuvée par l'utilisateur en conversation le 2026-12-09** :
six fichiers synthétiques à créer, dans l'environnement fictif `poc` et le
service `rag-service`. Les rôles sont explicites, sans héritage implicite.

| Document ID | Source URI relative au dépôt | Rôles d'accès |
|---|---|---|
| `runbook-md-01` | `ai/rag/sources/runbook-synthetique.md` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `note-pdf-01` | `ai/rag/sources/note-technique-synthetique.pdf` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `procedure-docx-01` | `ai/rag/sources/procedure-synthetique.docx` | `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `incidents-xml-01` | `ai/rag/sources/incidents-synthetiques.xml` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `alertes-csv-01` | `ai/rag/sources/alertes-synthetiques.csv` | `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `parametres-yml-01` | `ai/rag/sources/parametres-synthetiques.yml` | `MINDOPS_ADMIN` |

Cette liste autorise leur création ; elle ne prouve pas que les fichiers ou
les extracteurs existent ou sont sûrs. Une extension seule ne prouve pas le format.
Le terme `docs` désigne la documentation au sens large, pas l'ancien format
binaire Word `.doc` ; ce dernier n'est pas approuvé par cette décision.

### Droits d'accès et provenance

Principe validé : une configuration de confiance non secrète, versionnée et
protégée est la source unique des droits. Un responsable désigné y associe
chaque source, par exemple via `sourceUri` ou `documentId`, à `accessRoles`,
au périmètre `environment` / `service` et à la version. Les droits ne sont
pas déduits uniquement du texte du document ; les rôles proviennent d'une
autorité de confiance, jamais d'une valeur non vérifiée du demandeur.

- Rôles JWT approuvés : `MINDOPS_VIEWER`, `MINDOPS_OPERATOR` et
  `MINDOPS_ADMIN`, bornés par environnement et service. Une clé interne
  `X-Internal-Api-Key` doit disposer d'un périmètre restreint. L'autorité
  d'attribution des identités reste à définir. L'utilisateur est responsable
  de la configuration et des ACL du POC ; les valeurs des six sources figurent
  dans la liste ci-dessus.
- Accès autorisé si un rôle explicitement listé et les périmètres environnement
  et service de l'identité vérifiée correspondent à la configuration de la source.
- Source absente, identification ambiguë ou ACL absente/invalide : refus
  explicite et traçable, sans ingestion.
- Chaque fragment conserve l'identifiant et la référence de sa source, sa
  version, la date de la source lorsqu'elle est connue, la date d'ingestion
  et les droits issus de la configuration de confiance. Les deux dates ont
  des significations distinctes ; une date de source inconnue reste explicite.
- Révocation ou modification des ACL : définir avant exploitation comment
  retirer ou réviser les fragments existants et empêcher leur utilisation
  pendant la mise à jour ; ne pas supposer que les droits copiés restent valides.
- Révocation immédiate visée : retrait du rôle ou claim et rotation ou
  suppression de la clé interne. Un JWT déjà émis peut conserver ses claims
  jusqu'à expiration : leur seul retrait côté émetteur ne le révoque pas.
  Définir et tester un mécanisme de révocation effectif pour les jetons déjà
  émis, ainsi que la prise en compte immédiate de la rotation des clés ; ne pas
  déclarer cette garantie opérationnelle sans preuve.

Le code existant de lecture des logs vérifie notamment les dates, l'émetteur
et l'audience des JWT et extrait les rôles et périmètres des claims ; il ne
démontre pas une révocation immédiate des JWT déjà émis ni son application au
RAG. La clé interne utilisée pour les logs ne prouve pas non plus une gestion
de rotation immédiate pour le RAG.

### Politique de rédaction et traitement des secrets

Politique approuvée par l'utilisateur en conversation le 2026-12-09 : seules
des données synthétiques sont admises ; si un secret ou une donnée non
autorisée est détecté, rejeter le
document plutôt que le publier ou l'expurger automatiquement. Ne pas recopier
le contenu détecté dans les fragments, les erreurs, les logs ou les métadonnées.
Journaliser uniquement une référence sûre et un motif non sensible.

Les contrôles, leur périmètre et leur gestion d'erreur restent à définir,
implémenter et vérifier.
Une détection automatique peut manquer des secrets ; une source synthétique
n'est pas en soi une garantie d'absence de données sensibles. Les exemples et
tests de détection utilisent uniquement des valeurs fictives.

### Extraction, découpage et erreurs

- Découpage proposé par section, avec limites configurables et chevauchement
  éventuel : unité de mesure, algorithme, taille maximale, chevauchement et
  comportement sur contenu trop long **à approuver et tester**.
- Définir les limites de taille des fichiers et des sorties, d'exécution et de
  ressources ; refuser les formats non reconnus, documents invalides ou
  extraction incomplète selon une politique approuvée.
- Retourner une erreur explicite et traçable sans exposer de contenu ou de
  secrets ; ne pas traiter un échec comme une ingestion réussie.
- Contrat envisagé d'un fragment : identifiant, contenu autorisé, identifiant
  et référence de source, section ou localisation, version, date de source
  si connue, date d'ingestion et ACL. Aucun vecteur n'est produit par T13.

## Configuration et versions du POC

La proposition approuvée est une configuration de confiance versionnée et non
secrète, déclarant les six sources, leurs identifiants, versions et ACL de la
liste ci-dessus, ainsi que l'environnement et le service. Les services Ollama
et PostgreSQL/pgvector restent locaux ; les identifiants sont fournis par des
variables d'environnement, jamais enregistrés dans Git. Les versions et la
dimension d'embedding seront renseignées après mesure.

Exemple conceptuel non exécutable : les noms de propriétés et valeurs à définir
ne constituent ni une configuration effective ni une preuve de compatibilité.

```yaml
mindops:
  rag:
    enabled: false
    environment: poc
    service: rag-service
    sources-config: a-definir
    ollama:
      mode: local
    storage:
      type: pgvector
      mode: local
    chunking:
      strategy: a-definir
      max-size: a-definir
      overlap: a-definir
    embeddings:
      model: a-definir
      version: a-definir
      dimension: a-definir
```

### Preuves de compatibilité et limites

| Élément | Preuve disponible ou attendue | Statut |
|---|---|---|
| Spring Boot et Spring AI | La [documentation officielle Spring AI](https://docs.spring.io/spring-ai/reference/getting-started.html) indique que Spring AI 2.0.x prend en charge Spring Boot 4.0.x et 4.1.x. Cela appuie la combinaison proposée, sans prouver le fonctionnement de notre application. | Documenté au niveau des familles de versions. |
| Java 21, Spring Boot 4.1.1, Spring AI 2.0.3 | Sur la branche du socle associée à la [PR #31](https://github.com/coulzgit/mind-ops/pull/31), `.\mvnw.cmd test-compile --batch-mode --no-transfer-progress` a réussi et `.\mvnw.cmd -pl rag-service dependency:tree '-Dincludes=org.springframework.ai' --batch-mode --no-transfer-progress` a résolu les dépendances Spring AI 2.0.3. | Résolution obtenue ; aucun code RAG à compiler et aucune preuve de compatibilité à l'exécution. |
| Démarrage et intégrations | Sous Java 21.0.6, `.\mvnw.cmd -pl rag-service -am test --batch-mode --no-transfer-progress` démarre un contexte Spring Boot 4.1.1 / Spring AI 2.0.3 avec JDBC simulé et vérifie un échange HTTP d'embedding avec un serveur Ollama simulé. | Deux tests réussis ; deux tests locaux d'intégration ignorés en l'absence de configuration. Aucun appel à un service Ollama réel ni connexion pgvector réelle validé. |
| Modèles et extension pgvector | Vérifier versions, tags et digests, dimensions effectives des embeddings, licence, ressources et compatibilité avec la configuration de stockage retenue. | À vérifier ; ne pas inventer les versions ni les dimensions. |

Le socle de la PR #31 est intégré au dépôt. Avant de retenir une combinaison,
conserver les sources officielles et les résultats des tests associés ; ne pas
confondre démarrage isolé et compatibilité fonctionnelle avec les services réels.

Pendant T13, l'utilisateur a approuvé les vérifications techniques isolées
suivantes, distinctes du pipeline d'ingestion :
exécuter les tests locaux documentés dans `rag-service/README.md` avec un
modèle déjà installé et une base pgvector dédiée, relever les versions et la
dimension effective des embeddings, puis vérifier sa compatibilité avec le
stockage. Le test pgvector actuel utilise des embeddings simulés de dimension 3
et ne démontre pas cette compatibilité. Effectuer aussi un essai de génération
sur une question synthétique et consigner commandes, environnement et résultats.
Ces vérifications ne sont pas encore réalisées ; aucun test ignoré ou simulé
ne vaut preuve d'intégration réelle. Si elles échouent ou ne sont pas réalisées,
T12 reste ouverte et aucune compatibilité réelle n'est déclarée. Les tâches
ultérieures qui exigent T12 finalisée, notamment T14, restent bloquées.

## Matrice de décisions et d'approbations

Les propositions et leurs compromis figurent dans les sections référencées.
Les choix et rôles ci-dessous restent proposés sauf indication de validation
partielle. La date est celle de l'approbation effective ; la colonne preuve
distingue les décisions confirmées des éléments encore attendus.
Pour chaque accord, consigner le nom et le rôle du responsable, la date, le
périmètre approuvé et une référence vérifiable. « À valider » ne vaut pas accord.

| Décision à approuver | Section détaillée | Choix final proposé | Responsable proposé | Date d'approbation | Preuve attendue | Statut |
|---|---|---|---|---|---|---|
| Sources initiales et formats | [Sources et formats](#sources-et-formats) | Six documents synthétiques nommés, avec leurs rôles et périmètres. | Utilisateur | 2026-12-09 | Liste approuvée en conversation ; [périmètre initial](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549045378). | Liste approuvée ; fichiers à créer |
| Rôles, ACL et autorité de configuration | [Droits d'accès et provenance](#droits-daccès-et-provenance) | Configuration de confiance versionnée ; rôles JWT et clé interne bornés par environnement et service ; révocation immédiate visée. | Utilisateur | 2026-12-09 | [Confirmation des principes](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549364776) et responsabilité POC approuvée en conversation. | Principes approuvés ; mise en œuvre et révocation à vérifier |
| Politique de rédaction et rejet des secrets | [Politique de rédaction et traitement des secrets](#politique-de-rédaction-et-traitement-des-secrets) | Rejet des secrets ou données interdites détectés, sans recopier leur contenu ; détection non exhaustive. | Utilisateur | 2026-12-09 | Politique approuvée en conversation. | Politique approuvée ; contrôles à implémenter et vérifier |
| Embeddings et génération : modèles et versions | [Décisions T12](#décisions-t12-à-instruire) | Ollama local ; EmbeddingGemma et Qwen3 4B candidats ; téléchargement autorisé si nécessaire. | Utilisateur | 2026-12-09 | Propositions POC approuvées en conversation ; versions, licences, ressources et évaluations à vérifier. | Candidats approuvés ; modèles exacts à vérifier |
| Stockage | [Décisions T12](#décisions-t12-à-instruire) | PostgreSQL et pgvector en local ; index compatible distinct ou reconstruit lors d'un changement de modèle. | Utilisateur | 2026-12-09 | [Choix confirmé](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549364776) ; version et configuration à vérifier. | Choix approuvé ; configuration non vérifiée |
| Flux cloud, coûts et données autorisées | [Décisions T12](#décisions-t12-à-instruire) et [flux](#flux-et-frontières-proposés) | POC local : 0 € cloud et aucun flux cloud ; activation future uniquement après accord explicite. | Utilisateur | 2026-12-09 | [Confirmation transcrite](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549364776) ; aucun fournisseur futur approuvé. | POC local approuvé ; cloud futur à approuver |
| Responsabilités Java et versions compatibles | [Décisions T12](#décisions-t12-à-instruire) et [compatibilité](#preuves-de-compatibilité-et-limites) | Java 21 et Spring AI ; ports et adaptateurs dans le module RAG, assemblage dans core-service. | Utilisateur | 2026-12-09 | Démarrage isolé avec doubles réussi ; services réels non vérifiés. | Orientation approuvée ; compatibilité réelle à vérifier |
| Extraction et limites de découpage T13 | [Extraction, découpage et erreurs](#extraction-découpage-et-erreurs) | Découpage par sections proposé ; fixer et tester les valeurs après essais. | Utilisateur | Après accord | Limites et comportement de dépassement à approuver ; résultats à produire lors de T13. | À valider |

La liste des sources initiales et la politique de rédaction ont été approuvées
distinctement. T12 reste partiellement validée : après les vérifications,
le responsable doit examiner les résultats et approuver explicitement la
décision finale. L'autorisation provisoire de débuter T13 ne constitue pas cette
approbation finale.

## Traçabilité des critères

| Critère | Preuve attendue avant validation |
|---|---|
| T12 — choix, alternatives, conséquences et limites | Tableau complété avec options retenues, compromis et limites. |
| T12 — sources, droits, stockage et flux approuvés | Références aux approbations explicites du responsable et coûts associés. |
| T12 — versions et responsabilités vérifiées | Sources et résultats vérifiables pour le couple de versions retenu et responsabilités des composants Java explicites. |
| T12 — livrables | Décision versionnée, contrats envisagés et configuration non secrète. |
| T13 — prérequis | T12 approuvée provisoirement, liste initiale des sources et politique de rédaction approuvées. |
| T12 — clôture après les essais pendant T13 | Résultats réels et versions, dimension effective et compatibilité pgvector consignés ; approbation finale explicite du responsable. |
| T13 — provenance et droits | Test d'un document synthétique produisant des fragments associés à sa source et à ses droits. |
| T13 — refus explicite | Tests de document invalide ou non autorisé avec erreur traçable sans contenu sensible. |
| T13 — limites et secrets | Tests des limites approuvées de découpage et de l'absence des valeurs secrètes fictives utilisées dans les sorties, sans prétendre détecter tous les secrets. |

Les éléments de preuve de T13 seront produits lors de son implémentation ; ce
modèle ne constitue ni un pipeline ni une validation de ses tests.
