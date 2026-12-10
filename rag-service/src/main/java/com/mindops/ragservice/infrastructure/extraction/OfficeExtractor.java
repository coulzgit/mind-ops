package com.mindops.ragservice.infrastructure.extraction;

import com.mindops.ragservice.application.exception.IngestionException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdfparser.PDFParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

final class OfficeExtractor {
    private final int maxExpandedBytes;
    private final int maxEntries;
    private final int maxPdfPages;

    OfficeExtractor(int maxExpandedBytes, int maxEntries, int maxPdfPages) {
        this.maxExpandedBytes = maxExpandedBytes;
        this.maxEntries = maxEntries;
        this.maxPdfPages = maxPdfPages;
    }

    String pdf(byte[] bytes) throws IOException {
        requirePdfEndMarker(bytes);
        try (RandomAccessReadBuffer source = new RandomAccessReadBuffer(bytes);
             PDDocument document = new PDFParser(source).parse(false)) {
            if (document.isEncrypted() || document.getNumberOfPages() > maxPdfPages
                    || document.getDocumentCatalog().getAcroForm() != null
                    || document.getDocumentCatalog().getNames() != null) {
                throw invalid();
            }

            int decoded = 0;
            for (PDPage page : document.getPages()) {
                if (!page.getAnnotations().isEmpty()
                        || page.getResources() != null && page.getResources().getXObjectNames().iterator().hasNext()) {
                    throw invalid();
                }
                try (InputStream input = page.getContents()) {
                    if (input != null) {
                        byte[] buffer = new byte[8192];
                        int count;
                        while ((count = input.read(buffer)) != -1) {
                            decoded += count;
                            if (decoded > maxExpandedBytes) {
                                throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
                            }
                        }
                    }
                }
            }
            BoundedWriter writer = new BoundedWriter(maxExpandedBytes);
            new PDFTextStripper().writeText(document, writer);
            return writer.toString();
        }
    }

    private void requirePdfEndMarker(byte[] bytes) {
        int end = bytes.length;
        while (end > 0 && (bytes[end - 1] == '\r' || bytes[end - 1] == '\n'
                || bytes[end - 1] == ' ' || bytes[end - 1] == '\t')) {
            end--;
        }
        byte[] marker = {'%', '%', 'E', 'O', 'F'};
        if (end < marker.length) {
            throw invalid();
        }
        for (int i = 0; i < marker.length; i++) {
            if (bytes[end - marker.length + i] != marker[i]) {
                throw invalid();
            }
        }
    }

    String docx(byte[] bytes) throws IOException {
        validateArchive(bytes);
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private void validateArchive(byte[] bytes) throws IOException {
        int total = 0;
        Set<String> names = new HashSet<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (!names.add(name) || names.size() > maxEntries || name.startsWith("/")
                        || name.contains("..") || name.contains("\\")
                        || name.startsWith("word/media/") || name.startsWith("word/embeddings/")
                        || name.startsWith("word/activeX/") || name.endsWith("vbaProject.bin")) {
                    throw invalid();
                }
                byte[] buffer = new byte[8192];
                int read;
                while ((read = zip.read(buffer)) != -1) {
                    total += read;
                    if (total > maxExpandedBytes) {
                        throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
                    }
                }
            }
        }
        if (!names.contains("[Content_Types].xml") || !names.contains("word/document.xml")) {
            throw invalid();
        }
    }

    private IngestionException invalid() {
        return new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
    }

    private static final class BoundedWriter extends Writer {
        private final StringBuilder text = new StringBuilder();
        private final int maximum;

        private BoundedWriter(int maximum) {
            this.maximum = maximum;
        }

        @Override
        public void write(char[] chars, int offset, int length) {
            if (length > maximum - text.length()) {
                throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
            }
            text.append(chars, offset, length);
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}

        @Override
        public String toString() {
            return text.toString();
        }
    }
}
