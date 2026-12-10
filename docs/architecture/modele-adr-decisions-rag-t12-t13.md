# Modèle d'ADR — Socle RAG et préparation de l'ingestion

## Statut et utilisation

**Statut : T12 approuvée définitivement le 2026-12-10 pour le périmètre POC.** Ce modèle rassemble les
décisions de [T12](../../.project-management/planning/issues/T12-decisions-rag.md) et les
décisions préalables à [T13](../../.project-management/planning/issues/T13-ingestion-rag.md).
Il ne remplace pas l'ADR-012 existant et ne prouve ni l'approbation de tous
les choix, ni la réalisation des tâches.

- Responsable unique du POC : l'utilisateur demandeur, pour les décisions,
  la configuration et les ACL. Les rôles applicatifs ne désignent pas une personne.
- Approbation des propositions POC : le 2026-12-09, en conversation :
  « J'approve les propositions ci-dessus ».
- Approbation finale de T12 : le 2026-12-10, en conversation, par l'utilisateur
  responsable du POC (« Approved »), après examen des essais réels Gemini et
  pgvector consignés ci-dessous et dans la [PR #41](https://github.com/coulzgit/mind-ops/pull/41).
  Elle couvre les décisions de la matrice pour le POC synthétique ; elle ne
  valide ni la qualité RAG, ni une utilisation en production.
- Dérogation approuvée le 2026-12-09 en conversation : T13 a pu commencer avec
  T12 approuvée provisoirement, jusqu'aux essais réels et à l'approbation finale
  du 2026-12-10.
- Périmètre approuvé : POC d'apprentissage avec données strictement synthétiques,
  stockage local et modèles Gemini cloud. Ce choix remplace les candidats
  Ollama locaux, indisponibles faute de ressources locales.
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
rédaction des données. T12 a été clôturée le 2026-12-10 après examen des
preuves techniques et approbation finale.

## Décisions T12 à instruire

Les décisions confirmées par l'utilisateur sont consignées dans la matrice ;
elles ne remplacent pas les vérifications techniques. Les points restant à
décider sont indiqués ci-dessous.

| Axe | Proposition et bénéfice | Alternative et compromis | Questions ouvertes |
|---|---|---|---|
| Sources | Documents synthétiques approuvés uniquement : faux runbooks, notes techniques et jeux de test multi-formats, sans données réelles ni données sensibles de production. | Documents internes ou de production : plus représentatifs, mais autorisations, confidentialité et expurgation plus complexes. | Créer les sources nominatives approuvées et valider les extracteurs ; tout connecteur réel exige une décision distincte. |
| Embeddings | `gemini-embedding-001`, dimension demandée de 768, derrière un port interchangeable. | [EmbeddingGemma via Ollama](https://ollama.com/library/embeddinggemma) local : évite le transfert cloud, mais les ressources locales sont insuffisantes. | Vérifier disponibilité gratuite, conditions, dimension effective, compatibilité pgvector et qualité en français. |
| Stockage | PostgreSQL avec pgvector en local : réutilisation d'un composant connu. | Moteur vectoriel dédié : fonctionnalités et dimensionnement distincts, mais infrastructure supplémentaire. | Version de l'extension, capacités locales, migration et contrôle d'accès ; réévaluer si volume ou latence l'exigent. |
| Génération | `gemini-flash-latest` derrière un port interchangeable : température 0,2, 2 048 tokens de sortie maximum, un candidat. Retenu par l'utilisateur le 2026-12-10 ; `gemini-2.5-flash` et d'autres modèles restent des options. | [Qwen3 4B via Ollama](https://ollama.com/library/qwen3:4b) local : évite le transfert cloud, mais les ressources locales sont insuffisantes. | L'alias `latest` peut changer de version sans préavis : relever la version effective lors des évaluations. Qualité des réponses et citations à évaluer. |
| Architecture Java | Java 21 pour le module RAG, avec Spring AI dans les adaptateurs ; `core-service` reste dédié à l'assemblage. | Intégration directe des SDK dans les cas d'utilisation : moins d'indirection, mais dépendance aux fournisseurs et tests moins isolés. | Vérifier les versions retenues et les responsabilités des ports et adaptateurs. |
| Accès | Source unique des droits : configuration de confiance non secrète, versionnée et protégée, associée à `sourceUri` ou `documentId` ; refus par défaut et filtrage avant constitution du contexte. | Confiance dans les métadonnées des documents ou filtrage après génération : plus simple, mais ne protège pas les contenus interdits. | Autorité d'attribution des identités et mécanisme de révocation effective à définir. |

Le budget cloud approuvé est de **0 €**, offre gratuite uniquement et sous
réserve d'éligibilité. Une alerte budgétaire ne garantit pas l'absence de frais.
L'utilisateur autorise uniquement les questions, contextes et fragments
strictement synthétiques, sans données personnelles, confidentielles, réelles
ou secrets : les embeddings recevraient fragments et questions, la génération
questions et contexte. Aucun appel réel avant vérification de l'éligibilité
gratuite et des conditions applicables au compte ; en cas de doute, s'abstenir.

Selon les [conditions Google](https://aistudio.google.com/docs/terms), le
traitement varie notamment selon l'offre et la région : les services gratuits
peuvent utiliser les contenus pour améliorer les produits et faire l'objet
d'une revue humaine, sous réserve des exceptions applicables. Une journalisation
temporaire peut exister et une région fixe n'est pas garantie. Il ne faut
promettre ni absence de rétention ni résidence des données non vérifiée.
La clé `GEMINI_API_KEY` reste externe à Git et n'est jamais communiquée en
conversation. Voir aussi les [tarifs](https://aistudio.google.com/docs/pricing)
et la [documentation embeddings](https://aistudio.google.com/docs/embeddings).

Ces choix de modèles sont **approuvés pour le POC** depuis le 2026-12-10, après
vérification de leur disponibilité et des essais réels. La comparaison sur un
jeu synthétique versionné de la pertinence des fragments, de la qualité des
réponses françaises, des citations et des refus hors contexte relève de T17.
Consigner les versions, les paramètres, les ressources consommées et les
résultats ; une évaluation RAG complète ne fait pas partie de T13.

L'approbation antérieure des candidats locaux et de leur téléchargement est
conservée comme historique ; le choix cloud synthétique et le budget de 0 €
approuvés ensuite la remplacent pour ce POC.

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
  PostgreSQL et de Gemini ; les intégrations passent par des ports et adaptateurs.
  Java est retenu pour les cas d'utilisation ; les contrats d'intégration et
  les permissions restent explicites.
- Le module `rag-service` porte les cas d'utilisation et leurs ports ; ses
  adaptateurs d'infrastructure pourront intégrer Gemini et pgvector. `core-service`
  se limite au démarrage et à l'assemblage. Ces responsabilités sont une cible,
  pas une preuve d'implémentation.
- Pour chaque flux, consigner le destinataire, les données transmises, les
  droits, la durée de conservation et l'approbation : **à compléter**.

## Décisions préalables à T13

### Sources et formats

Périmètre validé : uniquement des documents synthétiques approuvés, tels que
faux runbooks, notes techniques et jeux de test multi-formats, sans données
réelles ni données sensibles de production. Les exemples de test sont sous
`ai/rag/eval/fixtures/` ; les sources utilisées pour le POC sont déclarées dans
une configuration de confiance non secrète et lues depuis le stockage configuré.

| Format | Statut du périmètre | Points à valider avant support |
|---|---|---|
| Markdown (`md`) | Inclus dans le périmètre validé. | Encodage, chemins, taille et limites du découpage. |
| PDF (`pdf`) | Inclus dans le périmètre validé. | Extraction, fichiers chiffrés ou malformés, limites de pages et de ressources. |
| DOCX (`docx`) | Inclus dans le périmètre validé. | Choix d'extracteurs, fichiers malformés, contenu embarqué et limites de ressources. |
| XML (`xml`) | Inclus dans le périmètre validé. | Désactivation des entités externes et accès réseau, limites de profondeur et de taille. |
| CSV (`csv`) | Inclus dans le périmètre validé. | Encodage, séparateurs, taille et sensibilité des cellules ou métadonnées. |
| YAML (`yml`) | Inclus dans le périmètre validé. | Encodage, analyse sûre, limites de profondeur, d'alias et de taille. |

**Liste initiale approuvée par l'utilisateur en conversation le 2026-12-09** :
six fichiers synthétiques, dans l'environnement fictif `poc` et le
service `rag-service`. Les rôles sont explicites, sans héritage implicite.

| Document ID | Fixture relative au dépôt | Rôles d'accès |
|---|---|---|
| `runbook-md-01` | `ai/rag/eval/fixtures/runbook-synthetique.md` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `note-pdf-01` | `ai/rag/eval/fixtures/note-technique-synthetique.pdf` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `procedure-docx-01` | `ai/rag/eval/fixtures/procedure-synthetique.docx` | `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `incidents-xml-01` | `ai/rag/eval/fixtures/incidents-synthetiques.xml` | `MINDOPS_VIEWER`, `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `alertes-csv-01` | `ai/rag/eval/fixtures/alertes-synthetiques.csv` | `MINDOPS_OPERATOR`, `MINDOPS_ADMIN` |
| `parametres-yml-01` | `ai/rag/eval/fixtures/parametres-synthetiques.yml` | `MINDOPS_ADMIN` |

La liste du POC est déclarée dans `ai/rag/sources.tsv`, avec une empreinte par
fichier. Le catalogue distinct `ai/rag/eval/fixtures/sources.tsv` est réservé
aux tests automatisés. Ces chemins identifient les exemples versionnés dans le dépôt. Pour l'ingestion,
le catalogue emploie désormais une clé de stockage plate (le nom du fichier) :
le dossier local peut être externe et configuré, par exemple `D:\sources`.
Les exemples restent dans Git ; le stockage externe n'est pas renseigné
automatiquement. Les adaptateurs Google Drive, S3 et Backblaze B2 ne sont pas
encore implémentés. Le catalogue et les droits restent de confiance et doivent
être protégés, y compris lorsqu'ils sont externalisés.
Les fixtures testent actuellement l'ingestion ; elles ne constituent pas une
évaluation de modèle ni une validation pour la production.
Les exemples et extracteurs ne démontrent pas la sûreté ou la complétude
générale des formats ; leurs limites sont précisées dans `rag-service/README.md`.
Une extension seule ne prouve pas le format.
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

Des contrôles de marqueurs et des erreurs sans contenu sont implémentés pour
le POC ; leur périmètre ne garantit pas la détection de toutes les données
interdites et doit être complété par la revue des sources synthétiques.
Une détection automatique peut manquer des secrets ; une source synthétique
n'est pas en soi une garantie d'absence de données sensibles. Les exemples et
tests de détection utilisent uniquement des valeurs fictives.

### Extraction, découpage et erreurs

- Approbation en conversation le 2026-12-09 : fragments de 1 000 caractères
  Unicode au maximum, sans chevauchement, en privilégiant les sections puis
  les limites de mots. Les limites et leur application restent à tester.
- Taille maximale de 2 Mio par fichier ; rejeter explicitement les fichiers
  invalides, chiffrés ou impossibles à extraire complètement, ainsi que les
  extractions dépassant les limites de sécurité. Désactiver les accès réseau et
  les entités externes XML. Les limites des sorties et des ressources restent
  à définir et vérifier.
- Décision révisée le 2026-12-10 à la demande de l'utilisateur : ces valeurs,
  ainsi que les limites d'extraction (texte extrait, contenu décompressé,
  entrées DOCX, pages PDF, profondeur XML/YAML, taille YAML), sont les
  **valeurs par défaut** des propriétés `mindops.rag.ingestion.limits.*` ou des
  variables `MINDOPS_RAG_INGESTION_LIMITS_*`. Le code n'impose aucun plafond et
  refuse seulement les valeurs non positives ; toute valeur modifiée doit être
  consignée avec son environnement.
- Contrôles approuvés : rejeter les marqueurs courants de clé privée, de jeton
  Bearer et d'affectation explicite de mot de passe, clé API ou secret. Ne
  jamais recopier la valeur détectée. Cette détection n'est pas exhaustive.
- Retourner une erreur explicite et traçable sans exposer de contenu ou de
  secrets ; ne pas traiter un échec comme une ingestion réussie.
- Contrat envisagé d'un fragment : identifiant, contenu autorisé, identifiant
  et référence de source, section ou localisation, version, date de source
  si connue, date d'ingestion et ACL. Aucun vecteur n'est produit par T13.

## Configuration et versions du POC

La proposition approuvée est une configuration de confiance versionnée et non
secrète, déclarant les six sources, leurs identifiants, versions et ACL de la
liste ci-dessus, ainsi que l'environnement et le service. PostgreSQL/pgvector
reste local ; Gemini est cloud. Les identifiants sont fournis par des variables
d'environnement, jamais enregistrés dans Git. La dimension demandée de 768
reste à mesurer sur le service réel.

Exemple conceptuel non exécutable : les noms de propriétés et valeurs à définir
ne constituent ni une configuration effective ni une preuve de compatibilité.

```yaml
mindops:
  rag:
    enabled: false
    environment: poc
    service: rag-service
    sources-config: a-definir
    generation:
      provider: gemini
      model: gemini-flash-latest
      temperature: 0.2
      max-output-tokens: 2048
      candidate-count: 1
    storage:
      type: pgvector
      mode: local
    chunking:
      strategy: a-definir
      max-size: a-definir
      overlap: a-definir
    embeddings:
      model: gemini-embedding-001
      version: a-definir
      dimension: 768
```

### Preuves de compatibilité et limites

| Élément | Preuve disponible ou attendue | Statut |
|---|---|---|
| Spring Boot et Spring AI | La [documentation officielle Spring AI](https://docs.spring.io/spring-ai/reference/getting-started.html) indique que Spring AI 2.0.x prend en charge Spring Boot 4.0.x et 4.1.x. Cela appuie la combinaison proposée, sans prouver le fonctionnement de notre application. | Documenté au niveau des familles de versions. |
| Java 21, Spring Boot 4.1.1, Spring AI 2.0.3 | Sur la branche du socle associée à la [PR #31](https://github.com/coulzgit/mind-ops/pull/31), `.\mvnw.cmd test-compile --batch-mode --no-transfer-progress` a réussi et `.\mvnw.cmd -pl rag-service dependency:tree '-Dincludes=org.springframework.ai' --batch-mode --no-transfer-progress` a résolu les dépendances Spring AI 2.0.3. | Résolution obtenue ; aucun code RAG à compiler et aucune preuve de compatibilité à l'exécution. |
| Démarrage et intégrations | Sous Java 21.0.6, `.\mvnw.cmd -pl rag-service -am test --batch-mode --no-transfer-progress` démarre un contexte Spring Boot 4.1.1 / Spring AI 2.0.3 avec JDBC simulé et vérifie un échange HTTP d'embedding avec un serveur Ollama simulé. | Deux tests réussis ; deux tests locaux d'intégration ignorés lors de cet essai. Aucun appel à un service Ollama réel validé. |
| pgvector local, 2026-12-10 | Image `pgvector/pgvector:0.8.1-pg16`, digest `sha256:33198da2828a14c30348d2ccb4750833d5ed9a44c88d840a0e523d7417120337` ; PostgreSQL 16.12 et extension `vector` 0.8.1 constatés. Avec la base locale dédiée et Java 21.0.6, `.\mvnw.cmd -pl rag-service '-Dtest=PgvectorLocalIntegrationTest' test --batch-mode --no-transfer-progress` : 1 test réussi, 0 ignoré. | Insertion et recherche dans une table temporaire avec embeddings simulés de dimension 3 ; ne valide ni Gemini ni la dimension effective 768, ni une configuration de production. |
| Modèles et stockage final | Vérifier versions, dimensions effectives des embeddings, licence, ressources et compatibilité avec la configuration de stockage retenue. | À vérifier ; ne pas inventer les versions ni les dimensions. |
| Génération Gemini réelle, 2026-12-10 | Sous Java 21.0.6 et Spring AI 2.0.3, avec `MINDOPS_TEST_GEMINI=true` et la clé fournie par l'environnement, `.\mvnw.cmd -pl rag-service '-Dtest=GeminiLiveIntegrationTest' test --batch-mode --no-transfer-progress` : 1 test réussi, 0 ignoré. Modèle `gemini-flash-latest` (alias choisi par l'utilisateur pour cet essai isolé), température 0,2, 2 048 tokens maximum, un candidat, prompt synthétique unique. Éligibilité gratuite confirmée par l'utilisateur pour ce modèle. | Réponse texte non vide obtenue. Ne valide ni la qualité des réponses françaises, ni les citations, ni `gemini-2.5-flash`, qui reste une option. La version exacte derrière l'alias n'a pas été relevée. |
| Embeddings Gemini réels, 2026-12-10 | Même environnement, avec `MINDOPS_TEST_GEMINI_EMBEDDING=true` : `.\mvnw.cmd -pl rag-service '-Dtest=GeminiEmbeddingLiveIntegrationTest' test --batch-mode --no-transfer-progress` : 1 test réussi, 0 ignoré. Modèle `gemini-embedding-001`, dimension demandée 768, type `RETRIEVAL_DOCUMENT`, un texte synthétique. | Dimension effective constatée : **768**. Ne valide ni le stockage de ces vecteurs dans pgvector, ni la qualité de recherche en français. |
| Gemini et pgvector, 2026-12-10 | Même environnement et service Compose `pgvector` (`pgvector/pgvector:0.8.1-pg16`, base `mindops_vector_test`, rôle de test non administrateur), avec `MINDOPS_TEST_GEMINI_PGVECTOR=true` : `.\mvnw.cmd -pl rag-service '-Dtest=GeminiPgvectorLiveIntegrationTest' test --batch-mode --no-transfer-progress` : 1 test réussi, 0 ignoré. Deux fragments synthétiques vectorisés par `gemini-embedding-001` en 768 dimensions, stockés via `PgVectorStore` dans une table temporaire `vector(768)`, puis une question synthétique. | `vector_dims` = **768** ; le fragment pertinent est retrouvé en premier avec sa source, sa version et son rôle. Compatibilité de stockage Gemini/pgvector constatée sur cet essai. La question est vectorisée avec le type `RETRIEVAL_DOCUMENT` ; ne valide ni la qualité de recherche sur un corpus, ni le français, ni l'indexation T14. |

Le socle de la PR #31 est intégré au dépôt. Avant de retenir une combinaison,
conserver les sources officielles et les résultats des tests associés ; ne pas
confondre démarrage isolé et compatibilité fonctionnelle avec les services réels.

Pendant T13, les vérifications techniques isolées prévues, distinctes du
pipeline d'ingestion, portent désormais sur Gemini et une base pgvector locale
dédiée. Les tests Ollama documentés restent historiques et ne prouvent rien sur Gemini.
Les essais Gemini réels de génération et d'embeddings ont été réalisés le
2026-12-10 sur données synthétiques (voir le tableau ci-dessus) : la dimension
effective de `gemini-embedding-001` est 768, et ces vecteurs ont été stockés et
recherchés dans la base pgvector locale dédiée. Les preuves techniques
attendues pour T12 sont donc consignées et ont été approuvées le 2026-12-10.
Consigner commandes, environnement et résultats de chaque essai.
Un test ignoré ou des embeddings simulés ne prouvent pas cette compatibilité.
T12 est approuvée définitivement depuis le 2026-12-10. Les tâches ultérieures
restent conditionnées à leurs propres prérequis : T14 exige aussi T13.

## Matrice de décisions et d'approbations

Les propositions et leurs compromis figurent dans les sections référencées.
Les choix et rôles ci-dessous restent proposés sauf indication de validation
partielle. La date est celle de l'approbation effective ; la colonne preuve
distingue les décisions confirmées des éléments encore attendus.
Pour chaque accord, consigner le nom et le rôle du responsable, la date, le
périmètre approuvé et une référence vérifiable. « À valider » ne vaut pas accord.

| Décision à approuver | Section détaillée | Choix final proposé | Responsable proposé | Date d'approbation | Preuve attendue | Statut |
|---|---|---|---|---|---|---|
| Sources initiales et formats | [Sources et formats](#sources-et-formats) | Six documents synthétiques nommés, avec leurs rôles et périmètres. | Utilisateur | 2026-12-09 | Liste approuvée en conversation ; [périmètre initial](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549045378). | Liste approuvée ; exemples versionnés |
| Rôles, ACL et autorité de configuration | [Droits d'accès et provenance](#droits-daccès-et-provenance) | Configuration de confiance versionnée ; rôles JWT et clé interne bornés par environnement et service ; révocation immédiate visée. | Utilisateur | 2026-12-09 | [Confirmation des principes](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549364776) et responsabilité POC approuvée en conversation. | Principes approuvés ; mise en œuvre et révocation à vérifier |
| Politique de rédaction et rejet des secrets | [Politique de rédaction et traitement des secrets](#politique-de-rédaction-et-traitement-des-secrets) | Rejet des secrets ou données interdites détectés, sans recopier leur contenu ; détection non exhaustive. | Utilisateur | 2026-12-09 | Politique approuvée en conversation ; tests des marqueurs dans le module RAG. | Contrôles POC implémentés ; détection non exhaustive |
| Embeddings et génération : modèles et versions | [Décisions T12](#décisions-t12-à-instruire) | Gemini cloud : `gemini-embedding-001` en 768 dimensions et `gemini-flash-latest` aux paramètres ci-dessus. | Utilisateur | 2026-12-10 | Approbation finale en conversation ; essais réels réussis, dimension effective 768 ([PR #41](https://github.com/coulzgit/mind-ops/pull/41)). | Approuvé ; qualité et citations à évaluer en T17 |
| Stockage | [Décisions T12](#décisions-t12-à-instruire) | PostgreSQL et pgvector en local ; index compatible distinct ou reconstruit lors d'un changement de modèle. | Utilisateur | 2026-12-10 | [Choix confirmé](https://github.com/coulzgit/mind-ops/pull/32#issuecomment-7549364776) ; vecteurs Gemini 768 stockés et recherchés dans pgvector 0.8.1 local. | Approuvé ; configuration de production hors périmètre |
| Flux cloud, coûts et données autorisées | [Décisions T12](#décisions-t12-à-instruire) et [flux](#flux-et-frontières-proposés) | Gemini, uniquement données strictement synthétiques et offre gratuite, budget 0 €. | Utilisateur | 2026-12-10 | Éligibilité gratuite confirmée par l'utilisateur ; approbation finale en conversation. | Approuvé ; données synthétiques uniquement |
| Responsabilités Java et versions compatibles | [Décisions T12](#décisions-t12-à-instruire) et [compatibilité](#preuves-de-compatibilité-et-limites) | Java 21 et Spring AI ; ports et adaptateurs dans le module RAG, assemblage dans core-service. | Utilisateur | 2026-12-10 | Java 21.0.6, Spring Boot 4.1.1 et Spring AI 2.0.3 : essais réels Gemini et pgvector réussis. | Approuvé |
| Extraction et limites de découpage T13 | [Extraction, découpage et erreurs](#extraction-découpage-et-erreurs) | Fragments de 1 000 caractères Unicode maximum sans chevauchement ; fichiers limités à 2 Mio et rejet des marqueurs de secrets approuvés. | Utilisateur | 2026-12-09 | Paramètres approuvés en conversation ; tests et limites décrits dans `rag-service/README.md`. | Contrôles POC implémentés ; complétude générale non garantie |

La liste des sources initiales et la politique de rédaction ont été approuvées
distinctement. Après examen des essais réels, le responsable a approuvé
définitivement T12 le 2026-12-10, en conversation. Cette approbation ne couvre
ni la qualité RAG, à évaluer en T17, ni une utilisation en production.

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

Ce modèle ne constitue ni une validation complète de T13 ni une preuve de
compatibilité des services réels ; les résultats des tests doivent être
examinés séparément.
