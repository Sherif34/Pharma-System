package acceptance;

import java.util.ServiceLoader;
import org.opentest4j.TestAbortedException;

/** Tests with an unavailable application entry point are reported as skipped by JUnit. */
final class TestBinding {
    private TestBinding() {}

    static <T> T require(Class<T> type, String missingOperation) {
        return ServiceLoader.load(type).findFirst().orElseThrow(() ->
            new TestAbortedException("Blocked: " + missingOperation));
    }
}
