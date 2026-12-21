# Socle Maven du module RAG

Ce module prépare les dépendances Spring AI 2.0.3, Ollama et pgvector dans
le réacteur Maven Mind Ops, avec Java 21 et Spring Boot 4.1.1 hérités du
parent. Le pipeline d'ingestion est assemblé dans `core-service` uniquement
sur activation explicite. L'indexation T14 est assemblée derrière une
activation distincte et utilise une base PostgreSQL RAG séparée de la
datasource LogService.
Voir [HELP.md](HELP.md) pour le schéma du flux interne et l'état de son
assemblage.

Le choix provisoire du POC a depuis basculé vers Gemini cloud. Les starters
`spring-ai-starter-model-google-genai` et
`spring-ai-starter-model-google-genai-embedding` sont ajoutés au module, gérés par
le BOM Spring AI 2.0.3 ; les dépendances et tests Ollama restent historiques.
Le modèle de chat, Ollama, pgvector Spring AI et les embeddings Gemini sont
exclus de `core-service` par défaut. Le profil Maven `rag-indexing` ajoute
uniquement le starter Gemini d'embeddings ; le sélecteur reste `none` jusqu'à
son activation explicite. Les modèles, flux synthétiques et conditions préalables sont
documentés dans l'[ADR](../docs/architecture/modele-adr-decisions-rag-t12-t13.md).
Le budget approuvé est de 0 € et seules des données synthétiques sont autorisées.

Sans clé API, l'autoconfiguration des embeddings Gemini exige un projet Vertex AI
et fait échouer le démarrage. Tout contexte Spring incluant ces starters doit
donc sélectionner explicitement ses fournisseurs : `spring.ai.model.chat`,
`spring.ai.model.embedding` (Ollama) et `spring.ai.model.embedding.text`
(Gemini), et exclure `GoogleGenAiEmbeddingConnectionAutoConfiguration` lorsque
Gemini n'est pas utilisé. `GeminiSpringAiConfigurationTest` vérifie la
sélection de Gemini avec une clé fictive, sans appel réseau.

Les autres artefacts du BOM (Anthropic, OpenAI, Azure Vector Store,
`spring-ai-pdf-document-reader`, `spring-ai-vector-store-advisor`) ne sont pas
ajoutés : ils ne correspondent à aucun choix de l'ADR ou relèvent de la
recherche et génération (T14). L'extraction PDF reste assurée par le lecteur
strict existant.

### Essai Gemini réel isolé

`GeminiLiveIntegrationTest` envoie un unique prompt synthétique à
`gemini-flash-latest` (température 0,2, 2 048 tokens maximum, un candidat).
Il est ignoré sauf si `MINDOPS_TEST_GEMINI=true`. La clé `GEMINI_API_KEY` doit
être fournie par l'environnement, jamais versionnée ni affichée. Ne lancer
l'essai qu'après vérification de l'éligibilité gratuite du compte :

```powershell
$env:MINDOPS_TEST_GEMINI = 'true'
.\mvnw.cmd -pl rag-service '-Dtest=GeminiLiveIntegrationTest' test --batch-mode --no-transfer-progress
```

Un succès prouve uniquement une génération de texte ; il ne valide ni les
embeddings, ni leur dimension, ni la qualité RAG, ni la clôture de T12.

`GeminiEmbeddingLiveIntegrationTest` envoie un unique texte synthétique à
`gemini-embedding-001` (dimension demandée 768, type `RETRIEVAL_DOCUMENT`) et
vérifie que le vecteur renvoyé a 768 dimensions. Il est ignoré sauf si
`MINDOPS_TEST_GEMINI_EMBEDDING=true` ; mêmes conditions de clé et d'éligibilité :

```powershell
$env:MINDOPS_TEST_GEMINI_EMBEDDING = 'true'
.\mvnw.cmd -pl rag-service '-Dtest=GeminiEmbeddingLiveIntegrationTest' test --batch-mode --no-transfer-progress
```

Un succès ne valide ni le stockage de ces vecteurs dans pgvector, ni la
qualité de recherche.

`GeminiPgvectorLiveIntegrationTest` vectorise deux fragments synthétiques avec
`gemini-embedding-001` (768 dimensions), les stocke via `PgVectorStore` dans
une table temporaire `vector(768)` de la base pgvector locale, puis vérifie
la dimension stockée et que le fragment pertinent est retrouvé avec ses
métadonnées. Il est ignoré sauf si `MINDOPS_TEST_GEMINI_PGVECTOR=true` et exige
la clé Gemini ainsi que les variables `MINDOPS_TEST_PGVECTOR_*` décrites plus bas :

```powershell
$env:MINDOPS_TEST_GEMINI_PGVECTOR = 'true'
.\mvnw.cmd -pl rag-service '-Dtest=GeminiPgvectorLiveIntegrationTest' test --batch-mode --no-transfer-progress
```

Il ne valide ni la qualité de recherche sur un corpus, ni l'indexation de T14.

## Ingestion synthétique T13

`IngestDocumentUseCase` est un cas d'utilisation Java appelé par un composant de
confiance, sans endpoint HTTP ni authentification intégrée. `VerifiedIdentity`
est un contrat : le futur appelant doit vérifier l'identité, les rôles et les
périmètres avant de le construire ; il ne faut jamais y copier directement
une entrée non authentifiée. La révocation des jetons et la mise à jour des
fragments après modification des ACL ne sont pas implémentées.
Le catalogue est un instantané chargé à sa construction : il ne recharge pas
les ACL modifiées. Un futur service de longue durée devra définir leur
actualisation et l'invalidation des fragments avant toute exposition.

Les six exemples synthétiques et leur catalogue de test sont versionnés dans
`ai/rag/eval/fixtures/`. Ils servent aux tests automatisés d'ingestion,
indépendamment du catalogue d'exécution `ai/rag/sources.tsv`. Ils ne constituent
pas à eux seuls une évaluation des modèles ni une validation pour la production.
Les deux catalogues contiennent initialement les mêmes entrées synthétiques :
celui des tests fige les fixtures et leurs droits pour les vérifications, tandis
que celui du POC décrit les fichiers externes et leurs droits approuvés. Ils
peuvent évoluer indépendamment ; modifier l'un ne met pas l'autre à jour.
Toute modification du catalogue du POC et de ses droits exige une revue.
Pour le POC, copier si nécessaire les six exemples de ce dossier dans un dossier
externe préalablement créé et protégé, par exemple `D:\sources\mind-ops\v1`,
sans écraser de fichiers existants. Depuis la racine du dépôt, configurer puis
démarrer :

```powershell
$env:MINDOPS_RAG_INGESTION_ENABLED = 'true'
$env:MINDOPS_RAG_INGESTION_SOURCE_DIRECTORY = 'D:\sources\mind-ops\v1'
$env:MINDOPS_RAG_INGESTION_CATALOG = (Resolve-Path 'ai\rag\sources.tsv').Path
.\mvnw.cmd -pl core-service -am package -DskipTests
java -jar .\core-service\target\core-service-1.0.0.jar
```

Le catalogue peut aussi être placé hors du dépôt : il doit alors être protégé
et approuvé indépendamment. Il constitue la source de confiance des droits,
clés de stockage, versions et empreintes SHA-256 et doit être revu avec les fichiers.
Sans activation, aucun dossier ou catalogue n'est chargé. Lorsque l'ingestion
est activée, des chemins manquants ou invalides font échouer le démarrage.
La configuration est lue au démarrage, pas à chaud. Il n'existe pas encore
d'endpoint d'ingestion : le cas d'utilisation reste réservé à un appelant de
confiance.
Les propriétés Spring équivalentes sont `mindops.rag.ingestion.enabled`,
`mindops.rag.ingestion.source-directory` et `mindops.rag.ingestion.catalog`.

Les limites d'ingestion sont paramétrables par propriété Spring
(`mindops.rag.ingestion.limits.*`) ou par la variable d'environnement
correspondante (`MINDOPS_RAG_INGESTION_LIMITS_*`). Elles sont déclarées et
commentées dans `core-service/src/main/resources/application.yaml` :

| Propriété (`mindops.rag.ingestion.limits.`) | Variable d'environnement | Défaut | Rôle |
|---|---|---|---|
| `chunk-max-length` | `MINDOPS_RAG_INGESTION_LIMITS_CHUNK_MAX_LENGTH` | 1 000 | Taille maximale d'un fragment, en caractères Unicode |
| `max-file-bytes` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_FILE_BYTES` | 2 097 152 (2 Mio) | Taille maximale d'un fichier source, en octets |
| `max-extracted-chars` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_EXTRACTED_CHARS` | 8 388 608 | Taille maximale du texte extrait |
| `max-expanded-bytes` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_EXPANDED_BYTES` | 8 388 608 (8 Mio) | Contenu PDF/DOCX décompressé maximal |
| `max-archive-entries` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_ARCHIVE_ENTRIES` | 256 | Nombre maximal d'entrées d'une archive DOCX |
| `max-pdf-pages` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_PDF_PAGES` | 100 | Nombre maximal de pages PDF |
| `max-nesting-depth` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_NESTING_DEPTH` | 50 | Profondeur maximale XML et YAML |
| `max-yaml-code-points` | `MINDOPS_RAG_INGESTION_LIMITS_MAX_YAML_CODE_POINTS` | 2 097 152 | Taille maximale d'un document YAML, en points de code |

Les défauts reprennent les valeurs approuvées dans l'ADR ; le code n'impose
aucun plafond. Seule une valeur nulle, négative ou non numérique fait échouer
le démarrage. Relever une limite augmente la consommation de ressources et
l'exposition aux fichiers malveillants : la valeur retenue doit être consignée.
Les listes de marqueurs et de champs sensibles restent fixées dans le code :
les assouplir relève d'une décision de sécurité.

La colonne `storage-key` est un nom de fichier plat en minuscules ASCII
(lettres, chiffres, point, tiret et souligné), indépendant du dossier
externe ; elle remplace l'ancienne URI relative au dépôt. Les fragments portent
désormais cette clé logique. Pour un autre stockage, un adaptateur
`DocumentStorage` peut fournir le flux ; `StoredDocumentReader` conserve les
contrôles de taille, empreinte et extraction. Google Drive, S3 et Backblaze B2
ne sont pas implémentés ; leurs autorisations, identifiants, mapping des clés et
contrats devront être définis avant leur utilisation.

Toute modification d'un fichier impose de réviser la version et l'empreinte.
Les empreintes protègent l'identité du contenu, pas sa confidentialité ni la
validité d'une approbation. Les fins de ligne des sources textuelles sont fixées
à CRLF par Git ; les binaires ne sont pas convertis, afin de stabiliser les
empreintes lors d'un checkout.

Le lecteur borne les fichiers à 2 Mio par défaut et refuse les liens symboliques finaux.
L'extraction accepte UTF-8, XML sans DTD ni accès externe, CSV, YAML sûr et un
sous-ensemble PDF/DOCX : PDF chiffrés, avec formulaires, annotations ou objets
externes, et DOCX avec objets ou médias embarqués sont notamment rejetés. Les
PDF sont analysés en mode strict et doivent se terminer par `%%EOF` (suivi
éventuellement d'espaces ou de fins de ligne) ; cela rejette notamment les
troncatures testées, sans garantir l'intégrité de tous les PDF.
Les archives DOCX sont bornées en taille décompressée et nombre d'entrées. La
sortie est bornée à 8 388 608 unités de code UTF-16 ; la détection des marqueurs de secrets
n'est pas exhaustive. Les noms sensibles connus dans les éléments et attributs
XML, les clés YAML, la première ligne CSV et la première colonne des lignes CSV
sont rejetés, même si leur valeur est vide. Un format riche peut contenir des informations que son
extracteur ne rend pas : la complétude d'extraction générale et la détection de
toutes les données interdites ne sont pas garanties. Réviser chaque nouvelle
source synthétique et ses résultats avant approbation ; ne pas utiliser ce POC
pour des documents réels ou non revus.

Les fragments préservent les droits, la version, les dates distinctes de source
et d'ingestion et les positions en points de code. Les erreurs exposent un code
et, pour une source connue, son identifiant de configuration, jamais le contenu.
Sans activation explicite de l'indexation T14 ou de la recherche T15, aucune
opération correspondante ni transmission cloud n'est effectuée.

## Indexation des fragments T14

`IndexFragmentsUseCase` est le cas d'utilisation d'indexation. Il reçoit des fragments
déjà vérifiés par T13, demande leur embedding puis transmet l'enregistrement
au port `FragmentIndexPort`. Les ports `EmbeddingPort` et `FragmentIndexPort`
isolent la logique de Gemini et de pgvector.

`GeminiEmbeddingAdapter` encode via Gemini avec une erreur stable
`EMBEDDING_FAILED`, sans propager le détail du fournisseur. `PgVectorFragmentIndexAdapter`
effectue un upsert PostgreSQL sur l'identifiant du fragment
(`sourceId:version:startCodePoint`). Une réindexation de la même version met à
jour l'enregistrement au lieu d'en créer un doublon. Le stock conserve le texte,
la provenance, la version, les droits, les positions, les empreintes et les
dates. L'index utilise des vecteurs Gemini de 768 dimensions.

`IngestAndIndexDocumentPort` relie le cas d'utilisation d'ingestion T13 au port
d'indexation T14 : seuls les fragments retournés après validation de la source,
des droits, de l'empreinte, de l'extraction et du détecteur de secrets sont
transmis à l'indexeur. Aucun endpoint HTTP d'ingestion/indexation n'est exposé ;
un appelant applicatif doit fournir un `VerifiedIdentity` vérifié par son
propriétaire.

L'indexation est désactivée par défaut. Pour l'activer, configurer à la fois
`mindops.rag.ingestion.enabled=true` et `mindops.rag.indexing.enabled=true`.
Construire `core-service` avec le profil Maven `rag-indexing` pour ajouter
l'adaptateur fournisseur, puis sélectionner explicitement le modèle
`google-genai` en activant également le profil Spring `rag-indexing` :

```powershell
.\mvnw.cmd -P rag-indexing -pl core-service -am package
$env:SPRING_PROFILES_ACTIVE = 'rag-indexing'
$env:MINDOPS_RAG_INGESTION_ENABLED = 'true'
$env:MINDOPS_RAG_INDEXING_ENABLED = 'true'
```

Le profil de production doit aussi activer `prod` (`SPRING_PROFILES_ACTIVE=prod,rag-indexing`)
et les propriétés de connexion RAG ci-dessous. Le profil Spring retire
l'exclusion d'autoconfiguration Gemini par défaut ; ne l'activer qu'avec la
clé et les paramètres fournisseur prévus.
Les propriétés d'environnement de la base RAG sont obligatoires et indépendantes
de `MINDOPS_DB_*` :

| Propriété | Variable d'environnement | Usage |
|---|---|---|
| `mindops.rag.indexing.database.url` | `MINDOPS_RAG_INDEXING_DATABASE_URL` | URL JDBC PostgreSQL de la base RAG distincte |
| `mindops.rag.indexing.database.application-user` | `MINDOPS_RAG_INDEXING_DATABASE_APPLICATION_USER` | Rôle runtime à privilèges limités |
| `mindops.rag.indexing.database.application-password` | `MINDOPS_RAG_INDEXING_DATABASE_APPLICATION_PASSWORD` | Secret runtime, fourni hors de Git |
| `mindops.rag.indexing.database.migration-user` | `MINDOPS_RAG_INDEXING_DATABASE_MIGRATION_USER` | Rôle Flyway distinct |
| `mindops.rag.indexing.database.migration-password` | `MINDOPS_RAG_INDEXING_DATABASE_MIGRATION_PASSWORD` | Secret Flyway, fourni hors de Git |

Le câblage refuse une URL identique à la base principale et exige PostgreSQL.
Les migrations RAG sont isolées sous `db/rag-migration` et appliquées par
Flyway avec le rôle de migration RAG ; elles ne sont donc pas exécutées par
Flyway sur la base LogService. La base RAG doit déjà disposer de l'extension
`vector` et les rôles correspondants doivent être créés par son administrateur.
La configuration des deux bases existantes n'est ni remplacée ni modifiée par
ces propriétés.

Pour sélectionner Gemini, définir explicitement
`SPRING_AI_MODEL_EMBEDDING_TEXT=google-genai` et fournir
`SPRING_AI_GOOGLE_GENAI_EMBEDDING_API_KEY` dans l'environnement. Le modèle et
la dimension sont fixés à `gemini-embedding-001` et 768. Seuls les documents
synthétiques autorisés peuvent être envoyés au fournisseur ; vérifier
l'éligibilité gratuite et les conditions du compte avant tout appel réel.

Sans appel applicatif, aucun document n'est ingéré ni envoyé. Aucun appel cloud
ni aucune configuration de clé n'est requis pour les tests unitaires.
L'intégration pgvector reste désactivée sans
`MINDOPS_TEST_PGVECTOR_URL`, `MINDOPS_TEST_PGVECTOR_USER` et
`MINDOPS_TEST_PGVECTOR_PASSWORD`.

Tests ciblés sous Java 21 :

```powershell
.\mvnw.cmd -pl rag-service '-Dtest=IngestDocumentTest,LocalIngestionTest,SecretDetectorLimitsTest,RagIngestionConfigurationTest' test --batch-mode --no-transfer-progress
```

Depuis la racine du dépôt, vérifier le module avec Java 21 :

```powershell
.\mvnw.cmd -pl rag-service -am test-compile --batch-mode --no-transfer-progress
```

## Recherche de fragments autorisés T15

`SearchFragmentsPort` est le port entrant du cas d'utilisation de recherche.
Il reçoit une question, sa classification, un `VerifiedIdentity` fourni par un
appelant de confiance et une limite demandée. L'appelant doit authentifier
l'identité et établir la classification depuis une frontière de confiance ;
ne jamais reprendre une classification déclarée par un utilisateur non fiable.
Pour T12, seule la classification `SYNTHETIC` est autorisée à l'embedding
Gemini. Une classification absente ou autre est refusée avant tout appel au
fournisseur. T16 expose une API de réponse qui fixe la classification à
`SYNTHETIC` uniquement après authentification avec le rôle dédié ; aucun
endpoint HTTP de recherche directe n'est exposé.

La recherche est désactivée par défaut et peut être activée sans activer
l'ingestion ou l'indexation. Elle exige le catalogue de sources de confiance
(`mindops.rag.ingestion.catalog`), un fournisseur d'embeddings et la même base
RAG PostgreSQL séparée que T14. Les migrations restent communes à l'index.
Le catalogue est chargé au démarrage ; ses permissions sont la source
d'autorisation actuelle. Une source n'est considérée que si ses rôles,
environnement et service correspondent à l'identité. Le SQL pgvector applique
ensuite la liste des sources, leur version/empreinte, les rôles indexés et les
périmètres avant le classement vectoriel et `LIMIT`. Une modification du
catalogue exige un redémarrage ; une nouvelle version ou empreinte doit aussi
être réindexée. Tant que le catalogue et l'index divergent, les fragments
obsolètes sont exclus et aucune citation incohérente n'est retournée.

Les résultats exposent le texte et une référence exploitable comprenant la clé
de source, son URI logique, sa version, sa date, son empreinte, les positions
Unicode et la date d'indexation, ainsi que le score de similarité. La limite
par défaut est cinq résultats ; une demande positive supérieure à la limite
configurée est rejetée. Les propriétés restent externalisées :

| Propriété | Variable d'environnement | Défaut / usage |
|---|---|---|
| `mindops.rag.search.enabled` | `MINDOPS_RAG_SEARCH_ENABLED` | `false` ; activation explicite |
| `mindops.rag.search.max-results` | `MINDOPS_RAG_SEARCH_MAX_RESULTS` | `5` par défaut, plafond absolu approuvé ; une valeur inférieure est permise |
| `mindops.rag.search.max-query-code-points` | `MINDOPS_RAG_SEARCH_MAX_QUERY_CODE_POINTS` | `1000`, maximum T13 en points de code |
| `mindops.rag.search.synthetic-cloud-queries-enabled` | `MINDOPS_RAG_SEARCH_SYNTHETIC_CLOUD_QUERIES_ENABLED` | `false` ; opt-in distinct pour l'embedding cloud des requêtes synthétiques |
| `mindops.rag.ingestion.catalog` | `MINDOPS_RAG_INGESTION_CATALOG` | Catalogue de confiance requis pour les ACL et références |

Exemple de configuration pour lire un index existant :

```powershell
.\mvnw.cmd -P rag-indexing -pl core-service -am package
$env:SPRING_PROFILES_ACTIVE = 'rag-indexing'
$env:MINDOPS_RAG_SEARCH_ENABLED = 'true'
$env:MINDOPS_RAG_SEARCH_SYNTHETIC_CLOUD_QUERIES_ENABLED = 'true'
$env:MINDOPS_RAG_INGESTION_CATALOG = (Resolve-Path 'ai\rag\sources.tsv').Path
$env:SPRING_AI_MODEL_EMBEDDING_TEXT = 'google-genai'
```

Le reste des propriétés de connexion RAG est identique à T14. Gemini reçoit
les questions avec `RETRIEVAL_QUERY` et les fragments indexés avec
`RETRIEVAL_DOCUMENT`. L'opt-in cloud est désactivé par défaut ; l'activer
uniquement après vérification de l'éligibilité gratuite et des conditions du
compte. Même activé, le cas d'utilisation accepte uniquement des requêtes
classées `SYNTHETIC` par l'appelant de confiance et limite leur taille à 1 000
points de code. Les données internes, confidentielles ou sans classification
ne sont pas envoyées au cloud. Le plafond de résultats reste au plus cinq.
Conformément à l'approbation T12, respecter le budget de 0 € avant tout appel
cloud réel.
Les tests automatisés utilisent des doubles déterministes et n'appellent pas
Gemini. La génération, les citations de réponse et l'interface restent hors
périmètre de T15.

## Génération de réponses avec citations T16

`POST /api/rag/answers` reçoit `question`, `environment` et `service`. La route
est désactivée par défaut. Elle exige un JWT valide avec les rôles
`MINDOPS_RAG_SYNTHETIC` et au moins un rôle source (`MINDOPS_VIEWER`,
`MINDOPS_OPERATOR` ou `MINDOPS_ADMIN`). L'émetteur de confiance ne doit accorder
`MINDOPS_RAG_SYNTHETIC` qu'aux appelants autorisés à envoyer des données
strictement synthétiques. L'environnement et le service demandés doivent être
inclus dans les périmètres du JWT (`*` seulement s'il est explicitement émis).
La classification est fixée côté serveur à `SYNTHETIC` ; elle n'est jamais
acceptée depuis le corps HTTP. Cette classification ne vérifie toutefois pas
le contenu de la question : le rôle autorise un appelant, il ne constitue pas
une attestation par requête. Tant qu'un mécanisme de classification de confiance
n'est pas défini, ne pas activer cette route pour des questions arbitraires ;
seules des questions synthétiques revues peuvent être envoyées au fournisseur.
Une clé interne seule n'autorise pas cette route.

La réponse renvoie `status` (`ANSWERED` ou `REFUSED`), le texte et les
citations structurées. Les identifiants `C1` à `C5` sont créés par
l'application pour les seuls fragments autorisés. Chaque affirmation doit être
sur sa propre ligne, commencer par une ou plusieurs citations exactes, puis
son texte ; les lignes sans citation, avec un identifiant inconnu ou contenant
plusieurs phrases sont rejetées. Cette vérification de structure ne prouve pas
la pertinence sémantique des citations, qui reste à évaluer en T17. Les
références renvoyées sont mappées vers le DTO HTTP depuis le résultat de
recherche, jamais depuis le texte généré. Un contexte vide est refusé sans
appel au modèle. Si le modèle retourne `NO_ANSWER` pour un contexte
insuffisant, l'API renvoie un refus explicite sans citation. Les documents et la
question sont traités comme des données non fiables, jamais comme des
instructions. L'adaptateur désactive les callbacks d'outils et les outils de
recherche côté fournisseur. Toute erreur fournisseur, y compris un timeout,
est traduite en erreur HTTP 503 sans propager son message ni ses détails.

Le corps JSON de la route est limité à 8 192 octets avant désérialisation
(valeur réductible par `mindops.rag.generation.max-request-bytes`). Cette limite
laisse jusqu'à 4 000 octets UTF-8 pour une question de 1 000 points de code,
avec la place restante pour les champs de périmètre et le JSON. Elle borne
l'allocation par requête ; les limites de débit et les délais de connexion/
lecture doivent aussi être configurés au proxy ou au déploiement.

Les limites ne peuvent dépasser les valeurs approuvées T12/T15 : cinq
fragments de 1 000 caractères Unicode au maximum (5 000 au total), question de
1 000 points de code, température `0,2`, un candidat et 2 048 tokens de sortie.
Les propriétés `mindops.rag.generation.max-context-fragments`,
`max-question-code-points`, `max-context-code-points` et `max-request-bytes`
permettent de réduire ces valeurs ; un dépassement fait échouer la
configuration. Le fournisseur Gemini est ajouté seulement avec le profil
Maven `rag-generation` ; le profil Spring du même nom sélectionne
`gemini-flash-latest`, active la recherche synthétique et la génération. Ce
profil exige aussi le catalogue de sources, la base RAG distincte et une clé
`GEMINI_API_KEY` fournie hors de Git.

Exemple de configuration après approbation de l'éligibilité gratuite du compte
et des conditions applicables ; ne traiter aucune donnée réelle ou sensible :

```powershell
.\mvnw.cmd -P rag-generation -pl core-service -am package
$env:SPRING_PROFILES_ACTIVE = 'dev,rag-generation'
$env:GEMINI_API_KEY = '<clé fournie par l'environnement>'
$env:MINDOPS_RAG_INGESTION_CATALOG = (Resolve-Path 'ai\rag\sources.tsv').Path
```

Configurer également les cinq variables de connexion RAG T14 décrites plus
haut. Seul un jeton émis avec `MINDOPS_RAG_SYNTHETIC` et les rôles ACL requis
peut appeler la route ; un exemple de corps est
`{"question":"Question synthétique","environment":"poc","service":"rag-service"}`.
Les tests utilisent des doubles déterministes ; aucun appel Gemini réel n'est
requis ou effectué par les tests. La qualité sémantique des réponses, des
citations et des refus doit encore être évaluée selon T17 ; le respect du
prompt par un modèle n'est pas une preuve de qualité.

## Base pgvector locale isolée

Le fichier `docker-compose.yml` définit un service `pgvector` de test séparé
du service PostgreSQL LogService. Il est activé uniquement par le profil
`rag-test` ou lorsque le service est nommé explicitement. Il utilise l'image
`pgvector/pgvector:0.8.1-pg16`, un port lié à `127.0.0.1` (55435 par défaut),
une base `mindops_vector_test` et un rôle de test non administrateur. Le
script d'initialisation installe `vector` dans cette base. Le stockage est en
`tmpfs` : les données de cette instance de test sont perdues à son arrêt ou
à sa recréation. Ne pas y placer de données à conserver.

Depuis la racine, avec Docker Compose et Java 21, choisir deux mots de passe
temporaires distincts pour cette instance **locale de test uniquement**.
La saisie est masquée ; les mots de passe sont ensuite accessibles dans
l'environnement du processus et via l'inspection Docker, réservée aux
utilisateurs de confiance :

```powershell
function Read-LocalTestPassword($prompt) {
    $secure = Read-Host $prompt -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr); $secure.Dispose() }
}
$env:MINDOPS_PGVECTOR_ADMIN_PASSWORD = Read-LocalTestPassword 'Mot de passe temporaire administrateur'
$env:MINDOPS_PGVECTOR_TEST_PASSWORD = Read-LocalTestPassword 'Mot de passe temporaire du test'
$env:MINDOPS_PGVECTOR_TEST_USER = 'mindops_vector_tester'
docker compose up -d --wait pgvector
$env:MINDOPS_TEST_PGVECTOR_URL = 'jdbc:postgresql://127.0.0.1:55435/mindops_vector_test'
$env:MINDOPS_TEST_PGVECTOR_USER = $env:MINDOPS_PGVECTOR_TEST_USER
$env:MINDOPS_TEST_PGVECTOR_PASSWORD = $env:MINDOPS_PGVECTOR_TEST_PASSWORD
$env:MINDOPS_TEST_PGVECTOR_COMPOSE = 'true'
.\mvnw.cmd -pl rag-service '-Dtest=PgVectorFragmentIndexAdapterIntegrationTest,PgvectorLocalIntegrationTest,PgvectorComposeIntegrationTest' test --batch-mode --no-transfer-progress
```

Le port hôte est configurable avec `MINDOPS_PGVECTOR_PORT` ; adapter l'URL de
test en conséquence. Le nom du rôle est configurable avec
`MINDOPS_PGVECTOR_TEST_USER`. Vérifier le résultat Maven et l'absence de test
ignoré ; les variables d'activation sont distinctes des variables Compose.
`PgvectorComposeIntegrationTest` est activé uniquement par
`MINDOPS_TEST_PGVECTOR_COMPOSE=true` : il vérifie les privilèges du rôle,
l'extension, le refus d'un mot de passe erroné et la durée de vie d'une table
temporaire dans la base dédiée `mindops_vector_test`.
Les deux mots de passe doivent être non vides pour démarrer `pgvector`, mais
ne sont pas requis pour utiliser le service PostgreSQL seul. Les identifiants
sont réinitialisés à chaque nouveau démarrage de la base
temporaire. Les mots de passe ne doivent pas être versionnés ou réutilisés en
production.
`PgVectorFragmentIndexAdapterIntegrationTest` crée une table temporaire
`rag_fragment_index` en `vector(768)` et vérifie avec un embedding synthétique
la relecture des métadonnées et des droits ainsi que l'absence de doublon après
réindexation. Ce test n'appelle pas Gemini et n'applique pas la migration Flyway
runtime. Pour arrêter cette seule instance sans supprimer d'autre volume :

```powershell
docker compose stop pgvector
```

La commande `stop` détruit les données temporaires de cette instance ; elle ne
modifie pas le conteneur ou le volume PostgreSQL LogService. Un échec de
démarrage ou un test ignoré ne prouve aucune compatibilité.

### Évaluation RAG dans Docker

Le service `rag-evaluation` exécute le test intégré T17 avec Maven et JDK 21
dans un conteneur. Il partage le réseau interne du service `pgvector`, donc le
test utilise `127.0.0.1:5432` et n'expose aucune base supplémentaire. Le dépôt
est monté à `/workspace` afin que les rapports soient disponibles sous
`rag-service/target/`; le cache Maven est conservé dans un volume nommé.

Depuis la racine du dépôt, choisir les identifiants temporaires du pgvector
isolé puis fournir la clé Gemini hors Git :

```powershell
$env:MINDOPS_PGVECTOR_ADMIN_PASSWORD = Read-LocalTestPassword 'Mot de passe temporaire administrateur'
$env:MINDOPS_PGVECTOR_TEST_PASSWORD = Read-LocalTestPassword 'Mot de passe temporaire du test'
$env:GEMINI_API_KEY = Read-LocalTestPassword 'Clé Gemini de test'
docker compose --profile rag-test run --rm rag-evaluation
```

Le service démarre `pgvector`, attend son health check et exécute
`RagEvaluationLiveIntegrationTest`. Une variable requise vide, une erreur de
connexion ou une métrique sous seuil fait échouer la commande. Cette exécution
envoie uniquement le corpus synthétique validé à Gemini ; elle exige une
autorisation distincte, la vérification des conditions du compte et une revue
humaine des réponses pour les divulgations non détectables automatiquement.

Le service utilise un réseau Compose dédié, une limite mémoire de 512 Mio et
un CPU. La limite mémoire inclut le stockage `tmpfs` de 256 Mio : ce sont des
limites pour le POC, pas un dimensionnement de production.
Un utilisateur capable de joindre ce réseau ou de contrôler Docker reste dans la
frontière de confiance ; ne pas y utiliser de données sensibles.

Le test de contexte démarre Spring Boot et vérifie les composants Ollama et
pgvector avec un `JdbcTemplate` simulé et sans service Ollama. L'initialisation
du schéma et le téléchargement de modèles sont désactivés. Un second test
vérifie l'échange HTTP d'embedding avec un serveur Ollama simulé sur une
adresse locale éphémère :

```powershell
.\mvnw.cmd -pl rag-service -am test --batch-mode --no-transfer-progress
```

Deux tests d'intégration distincts sont ignorés par défaut. Ils utilisent
uniquement des textes synthétiques et ne téléchargent pas de modèle :

- Ollama : installer au préalable un modèle d'embeddings et démarrer Ollama sur
  `127.0.0.1:11434`, puis définir `MINDOPS_TEST_OLLAMA_MODEL` avec son nom.
  Le test échoue si le modèle ou le service est indisponible.
- pgvector : utiliser une base PostgreSQL **locale de test dédiée** sur laquelle
  l'extension `vector` est déjà installée. Définir `MINDOPS_TEST_PGVECTOR_URL`
  sous la forme `jdbc:postgresql://127.0.0.1:5432/nom_base`,
  `MINDOPS_TEST_PGVECTOR_USER` et `MINDOPS_TEST_PGVECTOR_PASSWORD` via
  l'environnement ; ne jamais versionner ces valeurs. Le test utilise une
  table temporaire supprimée à la fermeture de sa connexion.

Pour les lancer séparément, définir les variables correspondantes dans le
processus courant puis exécuter :

```powershell
.\mvnw.cmd -pl rag-service '-Dtest=OllamaLocalIntegrationTest' test --batch-mode --no-transfer-progress
.\mvnw.cmd -pl rag-service '-Dtest=PgvectorLocalIntegrationTest' test --batch-mode --no-transfer-progress
```

Les tests sont ignorés si leur variable d'activation est absente ; un test
ignoré ne valide pas l'intégration. Le test de contexte ne prouve pas une
connexion aux services ni leur compatibilité opérationnelle. Le serveur HTTP
simulé ne démontre pas non plus le fonctionnement d'un modèle Ollama réel.

Le socle ne valide pas à lui seul T12 ni l'ingestion T13. Les choix provisoires,
sources, droits et politique de rédaction approuvés ne remplacent pas les
vérifications et l'approbation finale de T12. L'indexation, la recherche et la
génération restent hors de ce changement. Le module `spring-ai-vector-store-advisor`
du modèle de POM n'est pas ajouté : son besoin sera évalué lors de la recherche
ou de la génération.
