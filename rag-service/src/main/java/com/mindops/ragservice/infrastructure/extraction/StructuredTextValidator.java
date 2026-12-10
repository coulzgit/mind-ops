package com.mindops.ragservice.infrastructure.extraction;

import com.mindops.ragservice.application.exception.IngestionException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.xml.sax.helpers.DefaultHandler;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

final class StructuredTextValidator {
    private final int maxNestingDepth;
    private final int maxYamlCodePoints;

    StructuredTextValidator(int maxNestingDepth, int maxYamlCodePoints) {
        this.maxNestingDepth = maxNestingDepth;
        this.maxYamlCodePoints = maxYamlCodePoints;
    }

    void xml(byte[] bytes) throws ParserConfigurationException, SAXException, IOException {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        var parser = factory.newSAXParser();
        parser.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        parser.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        parser.parse(new ByteArrayInputStream(bytes), new DefaultHandler() {
            private int depth;

            @Override
            public void startElement(String uri, String localName, String qName, Attributes attributes)
                    throws SAXException {
                if (++depth > maxNestingDepth) {
                    throw new SAXException("XML nesting limit exceeded");
                }
                rejectField(qName);
                for (int i = 0; i < attributes.getLength(); i++) {
                    rejectField(attributes.getQName(i));
                }
            }

            @Override
            public void endElement(String uri, String localName, String qName) {
                depth--;
            }
        });
    }

    void csv(String text) throws IOException {
        try (CSVParser parser = CSVFormat.RFC4180.parse(new StringReader(text))) {
            for (var record : parser) {
                if (record.getRecordNumber() == 1) {
                    record.forEach(StructuredTextValidator::rejectField);
                } else if (record.size() > 0) {
                    rejectField(record.get(0));
                }
            }
        }
    }

    void yaml(String text) {
        LoaderOptions options = new LoaderOptions();
        options.setMaxAliasesForCollections(0);
        options.setNestingDepthLimit(maxNestingDepth);
        options.setCodePointLimit(maxYamlCodePoints);
        options.setAllowDuplicateKeys(false);
        inspectYaml(new Yaml(new SafeConstructor(options)).load(text));
    }

    private static void inspectYaml(Object value) {
        if (value instanceof Map<?, ?> map) {
            for (var entry : map.entrySet()) {
                if (entry.getKey() instanceof String key) {
                    rejectField(key);
                }
                inspectYaml(entry.getValue());
            }
        } else if (value instanceof Iterable<?> values) {
            values.forEach(StructuredTextValidator::inspectYaml);
        }
    }

    private static void rejectField(String name) {
        if (SensitiveField.matches(name)) {
            throw new IngestionException(IngestionException.Reason.SECRET_DETECTED);
        }
    }
}
