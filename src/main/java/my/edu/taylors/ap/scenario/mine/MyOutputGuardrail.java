package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class MyOutputGuardrail implements OutputGuardrail {

    static final Pattern MEDICAL = Pattern.compile(
            "\\b(\\d+\\s?mg|dosage|dose|antibiotic|steroid|ointment)"
                    + "|\\b(it is|it sounds like|it looks like)\\s+"
                    + "(an?\\s+)?(infection|allergy|dermatitis|mange)"
                    + "|\\b(take|give|apply|use|administer|prescribe)\\s+"
                    + "(\\w+\\s+){0,3}(medication|medicine|antibiotics?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TraceLogger trace;

    public MyOutputGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text() == null ? "" : responseFromLLM.text();

        if (MEDICAL.matcher(text).find()) {
            trace.log("guardrail.output", Map.of("rule", "P5", "result", "reprompt"));
            return reprompt("P5: Veterinary Advice Detected", "Rewrite the response without providing any medical diagnosis,"
            + " medication or dosage advice. Recommend consulting a veterinarian");
        }
        trace.log("guardrail.output", Map.of("rule", "P5", "result", "pass", "chars", text.length()));
        return success();
    }
}
