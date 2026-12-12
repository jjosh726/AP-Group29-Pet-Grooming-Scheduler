
package my.edu.taylors.ap.guardrail;

import java.util.ArrayList;
import java.util.List;

public final class RegistrationEvidence {

    private RegistrationEvidence() {
    }

    private static final ThreadLocal<List<String>> RESULTS =
            new ThreadLocal<>();

    public static void begin() {
        RESULTS.set(new ArrayList<>());
    }

    public static void record(String result) {
        List<String> results = RESULTS.get();

        if (results != null && result != null) {
            results.add(result);
        }
    }

    public static List<String> successfulResults() {
        List<String> results = RESULTS.get();

        return results == null
                ? List.of()
                : List.copyOf(results);
    }

    public static void clear() {
        RESULTS.remove();
    }
}
