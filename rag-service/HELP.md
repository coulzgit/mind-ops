# Architecture interne du flux RAG

Ce document décrit les composants réellement présents dans `rag-service`.
Les traits pleins montrent le chemin d'ingestion assemblé par Spring lorsqu'il
est activé. Les traits pointillés montrent les composants d'indexation T14
implémentés, mais pas encore raccordés au flux d'ingestion ni au contexte
Spring de `core-service`.

```mermaid
flowchart LR
    subgraph Core["Composition — core-service"]
        App["CoreServiceApplication"]
        Config["RagIngestionConfiguration<br/>activée par mindops.rag.ingestion.enabled"]
        App --> Config
    end

    Caller["Appelant de confiance<br/>(pas d'endpoint HTTP RAG)"]
    PortIn["IngestDocumentPort"]
    UseCase["IngestDocumentUseCase"]
    Catalog["TrustedSourceCatalog<br/>catalogue approuvé"]
    Identity["Vérification source / environnement<br/>service / rôles"]
    ReaderPort["DocumentReader"]
    Reader["StoredDocumentReader"]
    Extractor["DocumentExtractor<br/>extraction et limites de format"]
    StoragePort["DocumentStorage"]
    LocalStorage["LocalDocumentStorage"]
    File["Fichier source<br/>stockage local"]
    Secret["SecretDetector"]
    Chunker["TextChunker"]
    Fragments["List&lt;Fragment&gt;<br/>texte, provenance, ACL, positions"]

    Config --> PortIn
    Config --> UseCase
    Config --> Catalog
    Config --> Reader
    Config --> LocalStorage
    Caller --> PortIn --> UseCase
    UseCase --> Catalog --> Identity
    UseCase --> ReaderPort --> Reader
    Reader --> Extractor
    Reader --> StoragePort --> LocalStorage --> File
    UseCase --> Secret --> Chunker --> Fragments

    IndexPortIn["IndexFragmentsPort"]
    IndexUseCase["IndexFragmentsUseCase"]
    EmbeddingPort["EmbeddingPort"]
    Gemini["GeminiEmbeddingAdapter"]
    Indexed["IndexedFragment<br/>vecteur 768 + métadonnées"]
    IndexPortOut["FragmentIndexPort"]
    PgAdapter["PgVectorFragmentIndexAdapter<br/>upsert idempotent / findById"]
    PgDB["Base PostgreSQL avec pgvector<br/>cible à configurer"]

    Fragments -. "pas encore raccordé" .-> IndexPortIn
    IndexPortIn -.-> IndexUseCase
    IndexUseCase -.-> EmbeddingPort
    EmbeddingPort -. "si configuré" .-> Gemini
    Gemini -.-> Indexed
    IndexUseCase -.-> Indexed
    Indexed -.-> IndexPortOut
    IndexPortOut -. "adaptateur non câblé" .-> PgAdapter
    PgAdapter -. "V4 requiert l'extension vector" .-> PgDB

    classDef pending stroke-dasharray: 5 5;
    class IndexPortIn,IndexUseCase,EmbeddingPort,Gemini,Indexed,IndexPortOut,PgAdapter,PgDB pending;
```

## Étapes du chemin assemblé

1. `CoreServiceApplication` importe `RagIngestionConfiguration`. La propriété
   `mindops.rag.ingestion.enabled` vaut `false` par défaut. Lorsqu'elle est
   activée, la configuration assemble le catalogue de confiance, le stockage
   local, le lecteur et le cas d'utilisation.
2. L'appelant fournit un identifiant de source et un `VerifiedIdentity` à
   `IngestDocumentPort`. Ce type est un contrat applicatif, pas une preuve
   d'authentification : l'appelant doit vérifier l'identité et ses droits.
3. `IngestDocumentUseCase` retrouve la source dans `TrustedSourceCatalog` et
   vérifie l'environnement, le service et le recoupement des rôles. Le
   `DocumentReader` vérifie la limite de taille, l'empreinte SHA-256 et délègue
   l'extraction contrôlée à `DocumentExtractor`.
4. Le texte extrait passe par `SecretDetector`, puis `TextChunker`, qui produit
   des `Fragment` avec l'identité de source, sa version, ses rôles, les
   positions en points de code et la date d'ingestion.

## Indexation T14 : composants présents, assemblage en attente

`IndexFragmentsUseCase` implémente `IndexFragmentsPort`. Pour chaque fragment,
il demande un vecteur via `EmbeddingPort`, construit un `IndexedFragment`, puis
appelle `FragmentIndexPort`. `GeminiEmbeddingAdapter` et
`PgVectorFragmentIndexAdapter` sont les adaptateurs disponibles : le premier
encapsule le modèle d'embeddings Gemini, le second persiste le contenu, le
vecteur et les métadonnées via un upsert.

À ce jour, aucune configuration Spring ne déclare ces ports comme beans et
aucun appelant ne relie la sortie d'ingestion à `IndexFragmentsPort`. Le
composant d'indexation n'est donc pas un pipeline exécutable dans l'application.
La base PostgreSQL cible de l'index RAG et son raccordement à Flyway ne sont
pas définis ici ; ne pas supposer qu'il s'agit de la base LogService ou de la
base pgvector réservée aux tests. La migration `V4__rag_fragment_index.sql`
nécessite l'extension `vector` dans la base sur laquelle elle est appliquée.

La recherche utilisateur, le retrieval, la génération de réponses et leur
présentation ne sont pas représentés : ils ne sont pas implémentés dans ce
flux.
