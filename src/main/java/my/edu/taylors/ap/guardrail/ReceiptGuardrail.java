package my.edu.taylors.ap.guardrail;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;

public class ReceiptGuardrail implements OutputGuardrail {

    private final TraceLogger trace;

    public ReceiptGuardrail(TraceLogger trace) { this.trace = trace; }

    @Override
    public OutputGuardrailResult validate(AiMessage reply) {
        String id = ReceiptEvidence.missingId();
        if (id == null) {
            trace.log("guardrail.output", Map.of("rule", "receipt", "result", "pass"));
            return success();
        }
        trace.log("guardrail.output", Map.of(
                "rule", "receipt_missing", "result", "reprompt", "id", id));
        return reprompt("Receipt was not saved",
                "A booking was made but no receipt file exists yet. "
                        + "Call the write_file tool now. Path: the exports folder from your instructions, "
                        + "then /receipt-" + id + ".txt. Content: " + ReceiptEvidence.bookingResult()
                        + " plus the pet and service. Do not reply until write_file has returned. "
                        + "After write_file returns success, reply to the user with the full confirmation: "
                        + "pet, service, date, time, groomer and total price, and say the receipt was saved.");
    }
}