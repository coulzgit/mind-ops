package com.mindops.ragservice.infrastructure;

import com.mindops.ragservice.application.IngestionException;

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

final class DocumentExtractor {
    private static final int MAX_TEXT_LENGTH = 8 * 1024 * 1024;
    private final StructuredTextValidator structured = new StructuredTextValidator();
    private final OfficeExtractor office = new OfficeExtractor();

    String extract(String filename, byte[] bytes) {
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
            if (text.length() > MAX_TEXT_LENGTH) {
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
