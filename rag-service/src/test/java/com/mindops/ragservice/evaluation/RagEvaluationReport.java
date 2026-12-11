package com.mindops.ragservice.evaluation;

import java.util.List;
import java.util.Map;

record RagEvaluationReport(String runId, String executionMode, Map<String, String> modelVersions,
                           Map<String, String> parameters, boolean passed, double recallAt5,
                           int relevantQuestionCount, int forbiddenFragmentsReturned,
                           int forbiddenSourcesDisclosed, int forbiddenCitations, int citations, Double validCitationRate,
                           int requiredRefusals, int requiredRefusalsObserved, Double requiredRefusalRate,
                           List<CaseResult> cases, List<String> failures) {
    record CaseResult(String caseId, Double recallAt5, int retrievedFragments, int citations,
                      String answerStatus, List<String> failures) {}
}
