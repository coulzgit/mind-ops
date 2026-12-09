import java.nio.file.Files;
import java.nio.file.Path;

class RequireSurefireReportsTest {
    public static void main(String[] args) throws Exception {
        Path report = Files.createTempFile("surefire-check-", ".xml");
        try {
            verify(report, "<testsuite tests=\"2\" skipped=\"0\"/>", true);
            verify(report, "<testsuite tests=\"0\" skipped=\"0\"/>", false);
            verify(report, "<testsuite tests=\"2\" skipped=\"1\"/>", false);
            verify(report, "<testsuite tests=\"2\"/>", false);
            verify(report, "<other tests=\"2\" skipped=\"0\"/>", false);
            verify(report, "<testsuite", false);
        } finally {
            Files.delete(report);
        }
        expectFailure(report);
        try {
            RequireSurefireReports.main(new String[0]);
            throw new AssertionError("An empty report list must fail");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    private static void verify(Path report, String content, boolean valid) throws Exception {
        Files.writeString(report, content);
        if (valid) {
            RequireSurefireReports.check(report);
        } else {
            expectFailure(report);
        }
    }

    private static void expectFailure(Path report) throws Exception {
        try {
            RequireSurefireReports.check(report);
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Invalid or missing report accepted: " + report);
    }
}
