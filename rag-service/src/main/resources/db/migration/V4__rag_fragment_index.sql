CREATE TABLE IF NOT EXISTS rag_fragment_index (
    id text PRIMARY KEY,
    content text NOT NULL,
    source_id text NOT NULL,
    source_version text NOT NULL,
    source_date date,
    environment text NOT NULL,
    service text NOT NULL,
    roles text[] NOT NULL,
    sha256 text NOT NULL,
    start_code_point integer NOT NULL,
    end_code_point integer NOT NULL,
    ingested_at timestamptz NOT NULL,
    embedding vector(768) NOT NULL
);
