package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailRequest;
import dev.langchain4j.guardrail.InputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class OffTopicInputGuardrail implements InputGuardrail{

    static final Pattern OFF_TOPIC = Pattern.compile(
            "\\b(bubble sort|binary search|data structure|algorithm"
            + "|homework|assignment|mathematics"
            + "|politics|election|programming|write an essay"
            + "|stock market|cryptocurrency)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TraceLogger trace;

    public OffTopicInputGuardrail(TraceLogger trace){
        this.trace = trace;
    }

    @Override
    public InputGuardrailResult validate(InputGuardrailRequest request){
        Object original = request.requestParams() == null
                ? null : request.requestParams().variables().get("message");

        if(original != null){
            return check(original.toString());
        }
        return validate(request.userMessage());
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage){
        return check(userMessage.hasSingleText()
        ? userMessage.singleText() : "");
    }

    private InputGuardrailResult check(String text){
        if(OFF_TOPIC.matcher(text).find()){
          trace.log("guardrail.input", Map.of(
             "guardrail", "off-topic", "result", "blocked"
          ));
          return failure("Request failure. The entered request is outside " + "the application's scope.");
        }

        trace.log("guardrail.input", Map.of("guardrail", "off-topic", "result", "pass"));

        return success();
    }
}
