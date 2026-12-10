package com.mindops.ragservice.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.application.model.Source;
import com.mindops.ragservice.application.model.VerifiedIdentity;
import com.mindops.ragservice.application.service.SecretDetector;
import com.mindops.ragservice.application.service.TextChunker;
import com.mindops.ragservice.application.usecase.IngestDocumentUseCase;
import com.mindops.ragservice.infrastructure.catalog.TrustedSourceCatalog;
import com.mindops.ragservice.infrastructure.config.IngestionLimits;
import com.mindops.ragservice.infrastructure.extraction.DocumentExtractor;
import com.mindops.ragservice.infrastructure.ingestion.StoredDocumentReader;
import com.mindops.ragservice.infrastructure.ingestion.LocalDocumentReader;
import com.mindops.ragservice.infrastructure.storage.LocalDocumentStorage;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalIngestionTest {
    @TempDir Path temp;
    private final DocumentExtractor extractor = new DocumentExtractor();

    @Test
    void ingestsAllApprovedExamplesWithTrustedMetadata() throws Exception {
        Path root = Path.of("..").toAbsolutePath().normalize();
        var catalog = new TrustedSourceCatalog(root.resolve("ai/rag/eval/fixtures/sources.tsv"));
        var reader = new LocalDocumentReader(root.resolve("ai/rag/eval/fixtures"));
        var ingestion = new IngestDocumentUseCase(catalog, reader, new SecretDetector(), new TextChunker(1000), Clock.systemUTC());
        var admin = new VerifiedIdentity("poc", "rag-service", Set.of("MINDOPS_ADMIN"));
        var expected = Map.of(
                "runbook-md-01", "Runbook synthétique",
                "note-pdf-01", "Note synthetique",
                "procedure-docx-01", "Procedure synthetique",
                "incidents-xml-01", "Latence fictive",
                "alertes-csv-01", "alerte de démonstration",
                "parametres-yml-01", "demonstration");
        for (String id : List.of("runbook-md-01", "note-pdf-01", "procedure-docx-01",
                "incidents-xml-01", "alertes-csv-01", "parametres-yml-01")) {
            var fragments = ingestion.ingest(id, admin);
            assertThat(fragments).isNotEmpty().allSatisfy(fragment -> {
                assertThat(fragment.source().id()).isEqualTo(id);
                assertThat(fragment.source().roles()).contains("MINDOPS_ADMIN");
                assertThat(fragment.text()).isNotBlank();
            });
            assertThat(fragments.stream().map(fragment -> fragment.text()).reduce("", String::concat))
                    .contains(expected.get(id));
            if (id.equals("note-pdf-01")) {
                assertThat(fragments.get(0).text().strip())
                        .isEqualTo("Note synthetique : verifier le service de demonstration.");
            }
            if (id.equals("procedure-docx-01")) {
                assertThat(fragments.get(0).text().strip())
                        .isEqualTo("Procedure synthetique : consulter le tableau de bord de demonstration.");
            }
        }
    }

    @Test
    void rejectsXmlWithExternalEntityWithoutExposingContent() {
        String xml = "<!DOCTYPE x [<!ENTITY xxe SYSTEM \"file:///not-allowed\">]><x>&xxe;</x>";
        assertRejected("sample.xml", xml.getBytes(StandardCharsets.UTF_8));
        String deep = "<a>".repeat(51) + "x" + "</a>".repeat(51);
        assertRejected("sample.xml", deep.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsSensitiveStructuredFieldsWithoutExposingTheirValues() {
        for (var entry : Map.of(
                "sample.xml", "<root><password>fictional-value</password></root>",
                "attribute.xml", "<root api-key=\"fictional-value\"/>",
                "namespace.xml", "<r xmlns:x=\"urn:test\"><x:ToKeN>fictional-value</x:ToKeN></r>",
                "sample.csv", "name,password\nservice,fictional-value\n",
                "keyvalue.csv", "key,value\nsecret,fictional-value\n",
                "sample.yml", "nested:\n  - api-key: fictional-value\n").entrySet()) {
            assertThatThrownBy(() -> extractor.extract(entry.getKey(), entry.getValue().getBytes(StandardCharsets.UTF_8)))
                    .isInstanceOf(IngestionException.class)
                    .hasMessage("Ingestion rejected: SECRET_DETECTED")
                    .hasMessageNotContaining("fictional-value");
        }
    }

    @Test
    void rejectsTruncatedAndDamagedPdfRatherThanRecoveringPartialText() throws Exception {
        byte[] pdf = Files.readAllBytes(Path.of("..", "ai", "rag", "eval", "fixtures", "note-technique-synthetique.pdf"));
        for (int removed : new int[]{6, 20, 50, 100}) {
            assertRejected("sample.pdf", Arrays.copyOf(pdf, pdf.length - removed));
        }
        String original = new String(pdf, StandardCharsets.ISO_8859_1);
        String damaged = original.replaceFirst("startxref\\s+\\d+", "startxref\n999999");
        assertThat(damaged).isNotEqualTo(original);
        assertRejected("sample.pdf", damaged.getBytes(StandardCharsets.ISO_8859_1));
    }

    @Test
    void rejectsMalformedInputsAndUnknownFormats() {
        assertRejected("x.pdf", "not a pdf".getBytes(StandardCharsets.UTF_8));
        assertRejected("x.docx", "not a docx".getBytes(StandardCharsets.UTF_8));
        assertRejected("x.yml", "a: [".getBytes(StandardCharsets.UTF_8));
        assertRejected("x.yml", "x: &x [item]\ny: *x".getBytes(StandardCharsets.UTF_8));
        assertRejected("x.csv", "\"unterminated".getBytes(StandardCharsets.UTF_8));
        assertRejected("x.md", new byte[] {(byte) 0xc3, 0x28});
        assertRejected("x.txt", "text".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsEncryptedPdfAndExpandedDocxAboveLimit() throws Exception {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.protect(new StandardProtectionPolicy("owner-example", "user-example", new AccessPermission()));
            document.save(pdf);
        }
        assertRejected("x.pdf", pdf.toByteArray());

        ByteArrayOutputStream archive = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(archive)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            byte[] block = new byte[8192];
            for (int i = 0; i <= 1024; i++) {
                zip.write(block);
            }
        }
        assertThatThrownBy(() -> extractor.extract("x.docx", archive.toByteArray()))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: LIMIT_EXCEEDED");
    }

    @Test
    void rejectsOversizeFilesBeforeExtraction() throws Exception {
        Files.write(temp.resolve("large.md"), new byte[2 * 1024 * 1024 + 1]);
        var source = new Source("large", "large.md", "1", null,
                "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64));
        assertThatThrownBy(() -> new LocalDocumentReader(temp).read(source))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: LIMIT_EXCEEDED");
    }

    @Test
    void rejectsModifiedSourceWithoutReadingItsContentsIntoFragments() throws Exception {
        Files.writeString(temp.resolve("runbook.md"), "modified document");
        var source = new Source("runbook", "runbook.md", "1", null,
                "poc", "rag-service", Set.of("MINDOPS_ADMIN"), "0".repeat(64));
        assertThatThrownBy(() -> new LocalDocumentReader(temp).read(source))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: INVALID_DOCUMENT");
    }

    @Test
    void rejectsAmbiguousCatalog() throws Exception {
        Path manifest = temp.resolve("sources.tsv");
        String entry = "one|a.md|1|-|poc|rag-service|MINDOPS_ADMIN|" + "0".repeat(64) + "\n";
        Files.writeString(manifest, entry + entry);
        assertThatThrownBy(() -> new TrustedSourceCatalog(manifest))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void approvedRolesAreEnforcedForEveryConfiguredSource() throws Exception {
        Path root = Path.of("..").toAbsolutePath().normalize();
        var catalog = new TrustedSourceCatalog(root.resolve("ai/rag/eval/fixtures/sources.tsv"));
        var reader = new LocalDocumentReader(root.resolve("ai/rag/eval/fixtures"));
        var ingestion = new IngestDocumentUseCase(catalog, reader, new SecretDetector(), new TextChunker(1000), Clock.systemUTC());
        Map<String, Set<String>> expectedRoles = Map.of(
                "runbook-md-01", Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN"),
                "note-pdf-01", Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN"),
                "procedure-docx-01", Set.of("MINDOPS_OPERATOR", "MINDOPS_ADMIN"),
                "incidents-xml-01", Set.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN"),
                "alertes-csv-01", Set.of("MINDOPS_OPERATOR", "MINDOPS_ADMIN"),
                "parametres-yml-01", Set.of("MINDOPS_ADMIN"));
        for (var entry : expectedRoles.entrySet()) {
            for (String role : List.of("MINDOPS_VIEWER", "MINDOPS_OPERATOR", "MINDOPS_ADMIN")) {
                var identity = new VerifiedIdentity("poc", "rag-service", Set.of(role));
                if (entry.getValue().contains(role)) {
                    assertThat(ingestion.ingest(entry.getKey(), identity))
                            .isNotEmpty()
                            .allSatisfy(fragment -> assertThat(fragment.source().roles())
                                    .isEqualTo(entry.getValue()));
                } else {
                    assertThatThrownBy(() -> ingestion.ingest(entry.getKey(), identity))
                            .isInstanceOf(IngestionException.class)
                            .hasMessage("Ingestion rejected: ACCESS_DENIED [" + entry.getKey() + "]");
                }
            }
        }
    }

    @Test
    void acceptsFileAtExactByteLimitAndRejectsOneByteMore() throws Exception {
        byte[] bytes = "a".repeat(2 * 1024 * 1024).getBytes(StandardCharsets.UTF_8);
        Files.write(temp.resolve("boundary.md"), bytes);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        var source = new Source("boundary", "boundary.md", "1", null,
                "poc", "rag-service", Set.of("MINDOPS_ADMIN"), hash);
        var reader = new LocalDocumentReader(temp);
        assertThat(reader.read(source)).hasSize(2 * 1024 * 1024);
        Files.write(temp.resolve("boundary.md"), new byte[bytes.length + 1]);
        assertThatThrownBy(() -> reader.read(source))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: LIMIT_EXCEEDED");
    }

    @Test
    void rejectsInvalidAclAndDuplicateSourceUriInCatalog() throws Exception {
        Path manifest = temp.resolve("sources.tsv");
        String hash = "0".repeat(64);
        Files.writeString(manifest, "one|a.md|1|-|poc|rag-service||" + hash + "\n");
        assertThatThrownBy(() -> new TrustedSourceCatalog(manifest))
                .isInstanceOf(IllegalArgumentException.class);
        Files.writeString(manifest,
                "one|a.md|1|-|poc|rag-service|MINDOPS_ADMIN|" + hash + "\n"
                + "two|a.md|1|-|poc|rag-service|MINDOPS_VIEWER|" + hash + "\n");
        assertThatThrownBy(() -> new TrustedSourceCatalog(manifest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ambiguous trusted source configuration");
    }

    @Test
    void appliesConfiguredExtractionLimits() throws Exception {
        var limits = new IngestionLimits(1000, 1024, 8, 8 * 1024 * 1024, 2, 100, 2, 2 * 1024 * 1024);
        var limited = new DocumentExtractor(limits);
        assertThat(limited.extract("ok.xml", "<a>x</a>".getBytes(StandardCharsets.UTF_8))).isEqualTo("<a>x</a>");
        assertRejected(limited, "deep.xml", "<a><b><c/></b></a>", "INVALID_DOCUMENT");
        assertRejected(limited, "long.md", "123456789", "LIMIT_EXCEEDED");
        byte[] docx = Files.readAllBytes(Path.of("..", "ai", "rag", "eval", "fixtures", "procedure-synthetique.docx"));
        assertThatThrownBy(() -> limited.extract("x.docx", docx))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: INVALID_DOCUMENT");
        var yaml = new DocumentExtractor(new IngestionLimits(1000, 1024, 100, 1024, 256, 100, 50, 4));
        assertRejected(yaml, "long.yml", "a: 123456", "INVALID_DOCUMENT");
    }

    @Test
    void appliesConfiguredPdfPageAndExpandedSizeLimits() throws Exception {
        ByteArrayOutputStream twoPages = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.addPage(new PDPage());
            document.save(twoPages);
        }
        IngestionLimits defaults = IngestionLimits.defaults();
        var onePage = new DocumentExtractor(new IngestionLimits(1000, defaults.maxFileBytes(),
                defaults.maxExtractedChars(), defaults.maxExpandedBytes(), 256, 1, 50, defaults.maxYamlCodePoints()));
        assertThat(new DocumentExtractor().extract("x.pdf", twoPages.toByteArray())).isBlank();
        assertRejected(onePage, "x.pdf", twoPages.toByteArray(), "INVALID_DOCUMENT");

        var tinyExpansion = new DocumentExtractor(new IngestionLimits(1000, defaults.maxFileBytes(),
                defaults.maxExtractedChars(), 16, 256, 100, 50, defaults.maxYamlCodePoints()));
        byte[] pdf = Files.readAllBytes(Path.of("..", "ai", "rag", "eval", "fixtures", "note-technique-synthetique.pdf"));
        byte[] docx = Files.readAllBytes(Path.of("..", "ai", "rag", "eval", "fixtures", "procedure-synthetique.docx"));
        assertRejected(tinyExpansion, "x.pdf", pdf, "LIMIT_EXCEEDED");
        assertRejected(tinyExpansion, "x.docx", docx, "LIMIT_EXCEEDED");
    }

    @Test
    void configuredFileSizeLimitAcceptsExactBoundaryAndRejectsOneByteMore() throws Exception {
        byte[] bytes = "abcd".getBytes(StandardCharsets.UTF_8);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        Files.write(temp.resolve("four.md"), bytes);
        var source = new Source("four", "four.md", "1", null, "poc", "rag-service", Set.of("MINDOPS_ADMIN"), hash);
        IngestionLimits defaults = IngestionLimits.defaults();
        var storage = new LocalDocumentStorage(temp);
        var exact = new StoredDocumentReader(storage, new IngestionLimits(1000, 4, defaults.maxExtractedChars(),
                defaults.maxExpandedBytes(), 256, 100, 50, defaults.maxYamlCodePoints()));
        var smaller = new StoredDocumentReader(storage, new IngestionLimits(1000, 3, defaults.maxExtractedChars(),
                defaults.maxExpandedBytes(), 256, 100, 50, defaults.maxYamlCodePoints()));
        assertThat(exact.read(source)).isEqualTo("abcd");
        assertThatThrownBy(() -> smaller.read(source))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: LIMIT_EXCEEDED");
    }

    private void assertRejected(DocumentExtractor limited, String filename, byte[] bytes, String reason) {
        assertThatThrownBy(() -> limited.extract(filename, bytes))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: " + reason);
    }

    private void assertRejected(DocumentExtractor limited, String filename, String text, String reason) {
        assertThatThrownBy(() -> limited.extract(filename, text.getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: " + reason);
    }

    private void assertRejected(String filename, byte[] bytes) {
        assertThatThrownBy(() -> extractor.extract(filename, bytes))
                .isInstanceOf(IngestionException.class)
                .hasMessage("Ingestion rejected: INVALID_DOCUMENT");
    }
}
