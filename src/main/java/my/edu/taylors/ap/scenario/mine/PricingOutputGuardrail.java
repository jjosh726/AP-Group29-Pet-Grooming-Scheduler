package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailRequest;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.math.BigDecimal;

public class PricingOutputGuardrail implements OutputGuardrail{
    static final Pattern PRICE = Pattern.compile(
      "\\bRM\\s*(\\d+(?:\\.\\d{2})?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TraceLogger trace;

    public PricingOutputGuardrail(TraceLogger trace){
        this.trace = trace;
    }

    private Set<BigDecimal> getTrustedPrices(List<ChatMessage>messages){
        Set<BigDecimal> prices = new HashSet<>();

        for(int i = messages.size() -1; i >= 0; i--){
            ChatMessage message = messages.get(i);

            if(message instanceof UserMessage){
                break;
            }

            if(message instanceof ToolExecutionResultMessage result){
                if(Boolean.TRUE.equals(result.isError()) || !result.hasSingleText()){
                    continue;
                }

                String toolName = result.toolName();

                if(Set.of("estimate","quote","bookAppointment","checkAvailability","listServices","myAppointments","cancelAppointment").contains(toolName)){
                    Matcher matcher = PRICE.matcher(result.text());

                    while(matcher.find()){
                        prices.add(new BigDecimal(matcher.group(1)).stripTrailingZeros());
                    }
                }
            }
        }
        return prices;
    }
    @Override
    public OutputGuardrailResult validate(OutputGuardrailRequest request) {
        AiMessage response = request.responseFromLLM().aiMessage();
        String text = response.text() == null ? "" : response.text();

        List<ChatMessage> messages =
                request.requestParams().chatMemory().messages();

        Set<BigDecimal> trustedPrices = getTrustedPrices(messages);

        return check(text, trustedPrices);
    }

    public OutputGuardrailResult check(String text, Set<BigDecimal> trustedPrices) {
        Matcher matcher = PRICE.matcher(text);

        while (matcher.find()) {
            BigDecimal generatedPrice = new BigDecimal(matcher.group(1))
                    .stripTrailingZeros();

            if (!trustedPrices.contains(generatedPrice)) {
                trace.log("guardrail.output", Map.of(
                        "guardrail", "pricing",
                        "result", "reprompt",
                        "generatedPrice", generatedPrice.toPlainString(),
                        "trustedPrices", trustedPrices.toString()
                ));

                return reprompt("Incorrect or unverified pricing information",
                        "Rewrite the response without mentioning any monetary values. "
                                + "Explain that the price cannot currently be verified "
                                + "and ask the customer to request a new estimate.");
            }
        }

        trace.log("guardrail.output", Map.of(
                "guardrail", "pricing",
                "result", "pass"
        ));

        return success();
    }
}