
package my.edu.taylors.ap;

import dev.langchain4j.data.message.AiMessage;
import my.edu.taylors.ap.guardrail.RegistrationConfirmationGuardrail;
import my.edu.taylors.ap.guardrail.RegistrationEvidence;
import my.edu.taylors.ap.trace.TraceLogger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationConfirmationGuardrailTest {

    private final RegistrationConfirmationGuardrail guardrail;

    RegistrationConfirmationGuardrailTest() throws IOException {
        TraceLogger trace = new TraceLogger(
                Files.createTempDirectory("registration-test"),
                "TEST"
        );

        guardrail = new RegistrationConfirmationGuardrail(trace);
    }

    @BeforeEach
    void setUp() {
        RegistrationEvidence.begin();
    }

    @AfterEach
    void tearDown() {
        RegistrationEvidence.clear();
    }

    @Test
    void blocksFalseRegistrationConfirmation() {

        assertTrue(guardrail.validate(AiMessage.from(
                "Your new pet, Coco, has been successfully registered!"
        )).isReprompt());
    }

    @Test
    void acceptsSuccessfulRegistration() {

        RegistrationEvidence.record(
                "Pet jack has  been successfully registered with ID PET-008."
        );

        assertTrue(guardrail.validate(AiMessage.from(
                "Your new pet, Jack, has been successfully registered with ID PET-008!"
        )).isSuccess());
    }

    @Test
    void blocksIncorrectPetId() {

        RegistrationEvidence.record(
                "Pet Jack has  been successfully registered with ID PET-008."
        );

        assertTrue(guardrail.validate(AiMessage.from(
                "Jack has been successfully registered with ID PET-999!"
        )).isReprompt());
    }

    @Test
    void blocksIncorrectPetName() {

        RegistrationEvidence.record(
                "Pet Jack has  been successfully registered with ID PET-008."
        );

        assertTrue(guardrail.validate(AiMessage.from(
                "Coco has been successfully registered with ID PET-008!"
        )).isReprompt());
    }

    @Test
    void blocksPreviousRequestEvidence() {

        RegistrationEvidence.record(
                "Pet Jack has  been successfully registered with ID PET-008."
        );

        RegistrationEvidence.clear();
        RegistrationEvidence.begin();

        assertTrue(guardrail.validate(AiMessage.from(
                "Jack has been successfully registered with ID PET-008!"
        )).isReprompt());
    }

    @Test
    void allowsNormalGroomingResponse() {

        assertTrue(guardrail.validate(AiMessage.from(
                "Full grooming costs RM110.00."
        )).isSuccess());
    }
}
