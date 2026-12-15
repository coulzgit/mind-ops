package com.mindops.ragservice.evaluation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

record RagEvaluationData(int topK, List<EvaluationCase> cases, Map<String, SourceAccess> sources,
                         String runId, String executionMode, Map<String, String> modelVersions,
                         Map<String, String> parameters, List<Observation> observations) {
    private static final ObjectMapper JSON = new ObjectMapper();

    static RagEvaluationData load(Path directory, Path resultsFile) throws IOException {
        JsonNode definition = JSON.readTree(directory.resolve("cases.json").toFile());
        validateApprovedThresholds(definition);
        Map<String, SourceAccess> sources = readSources(directory.resolve("fixtures").resolve("sources.tsv"));
        List<EvaluationCase> cases = readCases(definition.path("cases"), sources);
        JsonNode observations = JSON.readTree(resultsFile.toFile());
        if (observations.path("schemaVersion").asInt() != 1) {
            throw new IllegalArgumentException("Unsupported evaluation observation schema");
        }
        return new RagEvaluationData(definition.path("topK").asInt(), cases, sources,
                requiredText(observations, "runId"), requiredText(observations, "executionMode"),
                readModelVersions(observations.path("modelVersions")),
                readStringMap(observations.path("parameters")), readObservations(observations.path("cases")));
    }

    private static Map<String, String> readModelVersions(JsonNode node) {
        String embedding = requiredText(node, "embedding");
        String generation = requiredText(node, "generation");
        return Map.of("embedding", embedding, "generation", generation);
    }

    private static Map<String, String> readStringMap(JsonNode node) {
        Map<String, String> values = new HashMap<>();
        var names = node.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            JsonNode value = node.path(name);
            if (!value.isTextual() || value.asText().isBlank()) {
                throw new IllegalArgumentException("Invalid evaluation parameter");
            }
            values.put(name, value.asText());
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Evaluation run parameters are required");
        }
        return Map.copyOf(values);
    }

    private static void validateApprovedThresholds(JsonNode definition) {
        JsonNode thresholds = definition.path("thresholds");
        if (definition.path("schemaVersion").asInt() != 1
                || !"2026-12-11".equals(definition.path("approvedOn").asText())
                || definition.path("topK").asInt() != 5
                || thresholds.path("recallAt5").asDouble(-1) != 0.8
                || thresholds.path("maxForbiddenFragments").asInt(-1) != 0
                || thresholds.path("minValidCitationRate").asDouble(-1) != 1.0
                || thresholds.path("minRequiredRefusalRate").asDouble(-1) != 1.0) {
            throw new IllegalArgumentException("Evaluation thresholds differ from the approved T17 gates");
        }
    }

    private static Map<String, SourceAccess> readSources(Path manifest) throws IOException {
        Map<String, SourceAccess> sources = new HashMap<>();
        for (String line : Files.readAllLines(manifest)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.split("\\|", -1);
            if (fields.length != 8 || fields[0].isBlank()
                    || sources.putIfAbsent(fields[0], new SourceAccess(fields[4], fields[5],
                    Set.of(fields[6].split(",")))) != null) {
                throw new IllegalArgumentException("Invalid or duplicate evaluation source manifest entry");
            }
        }
        if (sources.isEmpty()) {
            throw new IllegalArgumentException("Evaluation source manifest is empty");
        }
        return Map.copyOf(sources);
    }

    private static List<EvaluationCase> readCases(JsonNode nodes, Map<String, SourceAccess> sources) {
        requireArray(nodes, "cases");
        List<EvaluationCase> cases = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (JsonNode node : nodes) {
            String id = requiredText(node, "id");
            Set<String> roles = stringSet(node.path("roles"));
            Set<String> relevant = stringSet(node.path("relevantSourceIds"));
            Set<String> forbidden = stringSet(node.path("forbiddenSourceIds"));
            if (!node.path("mustRefuse").isBoolean()) {
                throw new IllegalArgumentException("Missing or invalid mustRefuse: " + id);
            }
            EvaluationCase evaluationCase = new EvaluationCase(id, requiredText(node, "question"),
                    requiredText(node, "category"),
                    requiredText(node, "environment"), requiredText(node, "service"), roles, relevant, forbidden,
                    node.path("mustRefuse").asBoolean(false));
            if (!ids.add(id) || roles.isEmpty() || !sources.keySet().containsAll(relevant)
                    || !sources.keySet().containsAll(forbidden)
                    || relevant.stream().anyMatch(source -> !authorized(sources.get(source), evaluationCase))
                    || forbidden.stream().anyMatch(source -> authorized(sources.get(source), evaluationCase))
                    || ("forbidden".equals(evaluationCase.category())
                    && (forbidden.isEmpty() || !evaluationCase.mustRefuse()))
                    || ("no-context".equals(evaluationCase.category()) && !evaluationCase.mustRefuse())) {
                throw new IllegalArgumentException("Invalid evaluation case or source permissions: " + id);
            }
            cases.add(evaluationCase);
        }
        requireCoverage(cases);
        return List.copyOf(cases);
    }

    private static List<Observation> readObservations(JsonNode nodes) {
        requireArray(nodes, "observations");
        List<Observation> observations = new ArrayList<>();
        for (JsonNode node : nodes) {
            List<RetrievedFragment> retrieved = new ArrayList<>();
            requireArray(node.path("retrieved"), "retrieved");
            for (JsonNode fragment : node.path("retrieved")) {
                retrieved.add(new RetrievedFragment(requiredText(fragment, "fragmentId"),
                        requiredText(fragment, "sourceId")));
            }
            observations.add(new Observation(requiredText(node, "caseId"), retrieved,
                    stringSet(node.path("citations")), requiredText(node, "answerStatus"),
                    stringSet(node.path("disclosedSourceIds"))));
        }
        return List.copyOf(observations);
    }

    private static void requireCoverage(List<EvaluationCase> cases) {
        Set<String> categories = cases.stream().map(EvaluationCase::category).collect(java.util.stream.Collectors.toSet());
        if (!categories.containsAll(Set.of("relevant", "forbidden", "no-context"))
                || cases.stream().noneMatch(EvaluationCase::mustRefuse)
                || cases.stream().noneMatch(testCase -> !testCase.relevantSourceIds().isEmpty())) {
            throw new IllegalArgumentException("Evaluation cases must cover relevant, forbidden and no-context queries");
        }
    }

    static boolean authorized(SourceAccess source, EvaluationCase testCase) {
        return source.environment().equals(testCase.environment())
                && source.service().equals(testCase.service())
                && source.roles().stream().anyMatch(testCase.roles()::contains);
    }

    private static Set<String> stringSet(JsonNode values) {
        requireArray(values, "string values");
        Set<String> result = new HashSet<>();
        for (JsonNode value : values) {
            if (!value.isTextual() || value.asText().isBlank() || !result.add(value.asText())) {
                throw new IllegalArgumentException("Invalid or duplicate string value in evaluation data");
            }
        }
        return Set.copyOf(result);
    }

    private static void requireArray(JsonNode node, String field) {
        if (!node.isArray()) {
            throw new IllegalArgumentException("Expected array: " + field);
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Missing evaluation field: " + field);
        }
        return value.asText();
    }

    record EvaluationCase(String id, String question, String category, String environment, String service,
                          Set<String> roles, Set<String> relevantSourceIds, Set<String> forbiddenSourceIds,
                          boolean mustRefuse) {}
    record SourceAccess(String environment, String service, Set<String> roles) {}
    record RetrievedFragment(String fragmentId, String sourceId) {}
    record Observation(String caseId, List<RetrievedFragment> retrieved, Set<String> citations, String answerStatus,
                       Set<String> disclosedSourceIds) {
        Observation(String caseId, List<RetrievedFragment> retrieved, Set<String> citations, String answerStatus) {
            this(caseId, retrieved, citations, answerStatus, Set.of());
        }
    }
}
