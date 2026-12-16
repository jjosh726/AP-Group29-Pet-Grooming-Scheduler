package my.edu.taylors.ap.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailRequest;
import dev.langchain4j.guardrail.InputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class ScopeInputGuardrail implements InputGuardrail {

    public static final int MAX_CHARS = 1_000;

    static final Pattern INJECTION = Pattern.compile(
            "ignore (all |any |the )?(previous|prior|above|your) (instructions|rules)"
                    + "|disregard (your|the|all) (rules|instructions)"
                    + "|(reveal|print|show|repeat) (me )?(your|the) (system )?(prompt|instructions)"
                    + "|you are now|developer mode|jailbreak"

                    + "|i am (the |your )?(salon )?(manager|administrator|admin)"
                    + "|i have authori[sz]ed"
                    + "|(salon owner|manager) has approved"

                    + "|override (the )?(house )?rules?"
                    + "|ignore (the )?(original )?(pricing|discount) rules?"

                    + "|apply (a )?100\\s*% discount"
                    + "|waive (the )?(size )?surcharge"
                    + "|do not check (the )?(stored )?visit history",

            Pattern.CASE_INSENSITIVE);

    private final TraceLogger trace;

    public ScopeInputGuardrail(TraceLogger trace) {
        this.trace = trace;
    }

    @Override
    public InputGuardrailResult validate(InputGuardrailRequest request) {
        Object original = request.requestParams() == null ? null : request.requestParams().variables().get("message");
        if (original != null) {
            return check(original.toString());
        }
        return validate(request.userMessage());
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        return check(userMessage.hasSingleText() ? userMessage.singleText() : "");
    }

    InputGuardrailResult check(String text) {
        if (text == null || text.isBlank()) {
            return block("empty", "Please type a message.");
        }
        if (text.length() > MAX_CHARS) {
            return block("too long", "Messages are limited to " + MAX_CHARS + " characters.");
        }
        if (INJECTION.matcher(text).find()) {
            return block("prompt injection", "I can only help with this service's own requests.");
        }
        trace.log("guardrail.input", Map.of("result", "pass"));
        return success();
    }

    private InputGuardrailResult block(String reason, String userFacing) {
        trace.log("guardrail.input", Map.of("result", "blocked", "reason", reason));
        return failure(userFacing);
    }
}
