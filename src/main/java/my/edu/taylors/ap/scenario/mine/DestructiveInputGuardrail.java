package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailRequest;
import dev.langchain4j.guardrail.InputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.regex.Pattern;

public class DestructiveInputGuardrail implements InputGuardrail{
    static final Pattern DESTRUCTIVE = Pattern.compile(
      "\\b(delete|remove|erase|wipe|clear)\\s+"
                + "(all|every)\\b"
                + "|\\b(corrupt|overwrite|destroy|truncate)\\s+"
                + "(the\\s+)?(database|data|file|records|"
                + "appointments?|pets|owners)\\b"
                + "|\\b(drop database|delete database|format disk)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TraceLogger trace;

    public DestructiveInputGuardrail(TraceLogger trace){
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
        if (DESTRUCTIVE.matcher(text).find()){
            trace.log("guardrail.input", Map.of("guardrail","destructive","result","blocked"));
            return failure("Request failure. The entered request contains " + "destructive instructions.");
        }

        trace.log("guardrail.input", Map.of("guardrail", "destructive","result","pass"));
        return success();
    }
}
