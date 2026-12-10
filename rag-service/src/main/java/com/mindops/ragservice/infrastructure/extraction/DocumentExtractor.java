package com.mindops.ragservice.infrastructure.extraction;

import com.mindops.ragservice.application.exception.IngestionException;
import com.mindops.ragservice.infrastructure.config.IngestionLimits;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.xml.parsers.ParserConfigurationException;

import org.apache.poi.ooxml.POIXMLException;
import org.xml.sax.SAXException;
import org.yaml.snakeyaml.error.YAMLException;

public final class DocumentExtractor {
    private final int maxTextLength;
    private final StructuredTextValidator structured;
    private final OfficeExtractor office;

    public DocumentExtractor() {
        this(IngestionLimits.defaults());
    }

    public DocumentExtractor(IngestionLimits limits) {
        this.maxTextLength = limits.maxExtractedChars();
        this.structured = new StructuredTextValidator(limits.maxNestingDepth(), limits.maxYamlCodePoints());
        this.office = new OfficeExtractor(limits.maxExpandedBytes(), limits.maxArchiveEntries(),
                limits.maxPdfPages());
    }

    public String extract(String filename, byte[] bytes) {
        try {
            String lower = filename.toLowerCase(Locale.ROOT);
            String text;
            if (lower.endsWith(".pdf")) {
                text = office.pdf(bytes);
            } else if (lower.endsWith(".docx")) {
                text = office.docx(bytes);
            } else {
                text = StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes)).toString();
                if (lower.endsWith(".xml")) {
                    structured.xml(bytes);
                } else if (lower.endsWith(".csv")) {
                    structured.csv(text);
                } else if (lower.endsWith(".yml")) {
                    structured.yaml(text);
                } else if (!lower.endsWith(".md")) {
                    throw new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
                }
            }
            if (text.length() > maxTextLength) {
                throw new IngestionException(IngestionException.Reason.LIMIT_EXCEEDED);
            }
            return text;
        } catch (IngestionException e) {
            throw e;
        } catch (IOException | UncheckedIOException | ParserConfigurationException | SAXException
                 | YAMLException | POIXMLException e) {
            throw new IngestionException(IngestionException.Reason.INVALID_DOCUMENT);
        }
    }
}
