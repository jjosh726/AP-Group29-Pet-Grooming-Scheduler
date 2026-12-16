
package my.edu.taylors.ap.guardrail;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class RegistrationConfirmationGuardrail
        implements OutputGuardrail {

    private final TraceLogger trace;

    private static final Pattern CONFIRMATION = Pattern.compile(
            "successfully registered"
                    + "|registration (is |was )?successful"
                    + "|has been registered"
                    + "|registration (is |was )?complete"
                    + "|registered successfully",
            Pattern.CASE_INSENSITIVE
    );

    public RegistrationConfirmationGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {

        String text = responseFromLLM.text() == null
                ? "" : responseFromLLM.text();

        if (CONFIRMATION.matcher(text).find()) {


            boolean verified = RegistrationEvidence.successfulResults()
                    .stream()
                    .anyMatch(result -> matchesRegistration(text, result));

            if (!verified) {
                trace.log("guardrail.output", Map.of(
                        "rule", "registration_confirmation",
                        "result", "reprompt",
                        "reason", "Unverified registration confirmation"
                ));

                return reprompt(
                        "Unverified registration confirmation",
                        "Do not claim registration succeeded without "
                                + "a successful registration tool result from "
                                + "the current request. If registration succeeded, "
                                + "quote the exact successful tool result. "
                                + "Otherwise, explain that registration "
                                + "has not been confirmed."
                );
            }
        }

        trace.log("guardrail.output", Map.of(
                "rule", "registration_confirmation",
                "result", "pass"
        ));

        return success();
    }
    private boolean matchesRegistration(String text, String result) {

        Pattern pattern = Pattern.compile(
                "^Pet (.+?) has\\s+been successfully registered "
                        + "with ID (PET-\\d+)\\.$"
        );

        java.util.regex.Matcher matcher = pattern.matcher(result);

        if (!matcher.matches()) {
            return false;
        }

        String petName = matcher.group(1);
        String petId = matcher.group(2);

        boolean nameMatches = Pattern.compile(
                "\\b" + Pattern.quote(petName) + "\\b",
                Pattern.CASE_INSENSITIVE
        ).matcher(text).find();

        boolean idMatches = Pattern.compile(
                "\\b" + Pattern.quote(petId) + "\\b",
                Pattern.CASE_INSENSITIVE
        ).matcher(text).find();

        return nameMatches && idMatches;
    }
}



