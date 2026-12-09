import java.nio.file.Path;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

class RequireSurefireReports {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("At least one Surefire report is required");
        }
        for (String path : args) {
            check(Path.of(path));
            System.out.println("Integration tests executed: " + path);
        }
    }

    static void check(Path report) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        Element root = factory.newDocumentBuilder().parse(report.toFile()).getDocumentElement();
        if (!"testsuite".equals(root.getTagName())
                || Integer.parseInt(root.getAttribute("tests")) <= 0
                || Integer.parseInt(root.getAttribute("skipped")) != 0) {
            throw new IllegalStateException("Tests missing or skipped in " + report);
        }
    }
}
