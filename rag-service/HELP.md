# Architecture interne du flux RAG

Ce document décrit les composants réellement présents dans `rag-service`.
Les traits pleins montrent les ports et composants raccordés. L'ingestion et
l'indexation sont désactivées par défaut et nécessitent chacune leur
configuration explicite.

```mermaid
flowchart LR
    subgraph Core["Composition — core-service"]
        App["CoreServiceApplication"]
        IngestConfig["RagIngestionConfiguration<br/>mindops.rag.ingestion.enabled"]
        IndexConfig["RagIndexingConfiguration<br/>mindops.rag.indexing.enabled"]
        App --> IngestConfig
        App --> IndexConfig
    end

    Caller["Appelant de confiance<br/>(pas d'endpoint HTTP RAG)"]
    IngestIndexPort["IngestAndIndexDocumentPort"]
    IngestIndexUseCase["IngestAndIndexDocumentUseCase"]
    IngestPort["IngestDocumentPort"]
    IngestUseCase["IngestDocumentUseCase"]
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

    IngestConfig --> IngestPort
    IngestConfig --> IngestUseCase
    IngestConfig --> Catalog
    IngestConfig --> Reader
    IngestConfig --> LocalStorage
    IndexConfig --> IngestIndexPort
    IndexConfig --> IngestIndexUseCase
    Caller --> IngestIndexPort --> IngestIndexUseCase
    IngestIndexUseCase --> IngestPort
    IngestPort --> IngestUseCase
    IngestUseCase --> Catalog --> Identity
    IngestUseCase --> ReaderPort --> Reader
    Reader --> Extractor
    Reader --> StoragePort --> LocalStorage --> File
    IngestUseCase --> Secret --> Chunker --> Fragments
    IngestIndexUseCase --> IndexPortIn

    IndexPortIn["IndexFragmentsPort"]
    IndexUseCase["IndexFragmentsUseCase"]
    EmbeddingPort["EmbeddingPort"]
    Gemini["GeminiEmbeddingAdapter"]
    Indexed["IndexedFragment<br/>vecteur 768 + métadonnées"]
    IndexPortOut["FragmentIndexPort"]
    PgAdapter["PgVectorFragmentIndexAdapter<br/>upsert idempotent / findById"]
    PgResources["RagDatabaseResources<br/>Hikari + Flyway isolés"]
    PgAdapter --> PgResources
    PgDB["Base PostgreSQL RAG distincte<br/>extension pgvector requise"]

    IndexConfig --> IndexUseCase
    IndexPortIn --> IndexUseCase
    IndexUseCase --> EmbeddingPort
    EmbeddingPort --> Gemini
    Gemini --> Indexed
    IndexUseCase --> Indexed
    Indexed --> IndexPortOut --> PgAdapter --> PgDB
    PgResources --> PgDB
```

## Étapes du chemin assemblé

1. `CoreServiceApplication` importe les configurations d'ingestion et
   d'indexation. `mindops.rag.ingestion.enabled` et
   `mindops.rag.indexing.enabled` valent `false` par défaut.
2. L'appelant de confiance fournit un identifiant de source et un
   `VerifiedIdentity` à `IngestAndIndexDocumentPort`. Ce type est un contrat
   applicatif, pas une preuve d'authentification : l'appelant doit vérifier
   l'identité et ses droits.
3. `IngestAndIndexDocumentUseCase` appelle d'abord
   `IngestDocumentPort`. `IngestDocumentUseCase` retrouve la source dans
   `TrustedSourceCatalog` et
   vérifie l'environnement, le service et le recoupement des rôles. Le
   `DocumentReader` vérifie la limite de taille, l'empreinte SHA-256 et délègue
   l'extraction contrôlée à `DocumentExtractor`.
4. Le texte extrait passe par `SecretDetector`, puis `TextChunker`, qui produit
   des `Fragment` avec l'identité de source, sa version, ses rôles, les
   positions en points de code et la date d'ingestion. Seuls ces fragments
   retournés par l'ingestion sont transmis à l'indexeur ; un refus d'ingestion
   interrompt le flux.
5. `IndexFragmentsUseCase` demande un vecteur via `EmbeddingPort`, construit un
   `IndexedFragment`, puis appelle `FragmentIndexPort`. `GeminiEmbeddingAdapter`
   encapsule le modèle Gemini ; le profil Maven et Spring `rag-indexing` active
   ce fournisseur et le sélecteur d'embeddings est `google-genai`.
6. `PgVectorFragmentIndexAdapter` persiste le contenu, le vecteur et les
   métadonnées via un upsert. `RagDatabaseResources` utilise des rôles distincts
   pour l'application et Flyway, et applique uniquement les migrations sous
   `db/rag-migration`. La base RAG doit être distincte de la base LogService et
   avoir l'extension `vector` déjà installée.

L'indexation nécessite également la connexion RAG configurée sous
`mindops.rag.indexing.database.*`. Elle ne modifie pas les configurations ni
les volumes PostgreSQL existants. L'activation et les variables sont décrites
dans le [README](README.md).

La recherche utilisateur, le retrieval, la génération de réponses et leur
présentation ne sont pas représentés : ils ne sont pas implémentés dans ce
flux.
