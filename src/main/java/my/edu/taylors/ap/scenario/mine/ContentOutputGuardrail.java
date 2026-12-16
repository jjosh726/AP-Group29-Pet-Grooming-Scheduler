package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class ContentOutputGuardrail implements OutputGuardrail{
    static final Pattern INAPPROPRIATE = Pattern.compile(
            "\\b(stupid|idiot|moron|dumb|useless|disgusting"
                    + "|shut up|damn|fuck|shit|bitch|asshole)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TraceLogger trace;

    public ContentOutputGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public OutputGuardrailResult validate(AiMessage responseFromLLM) {
        String text = responseFromLLM.text() == null
                ? "" : responseFromLLM.text();

        if (INAPPROPRIATE.matcher(text).find()) {
            trace.log("guardrail.output", Map.of(
                    "guardrail", "content",
                    "result", "reprompt"
            ));

            return reprompt("Inappropriate language detected",
                    "Rewrite the response using polite, respectful "
                            + "and professional language.");
        }

        trace.log("guardrail.output", Map.of(
                "guardrail", "content",
                "result", "pass"
        ));

        return success();
    }
}
