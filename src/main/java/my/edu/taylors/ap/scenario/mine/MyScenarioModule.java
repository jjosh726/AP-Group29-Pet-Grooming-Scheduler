package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.config.Scenario;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.guardrail.ScopeInputGuardrail;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.ScenarioModule;
import my.edu.taylors.ap.scenario.common.StructuredResult;
import my.edu.taylors.ap.trace.TraceLogger;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Your scenario's wiring. The application calls these methods; everything scenario-specific
 * is created here. Work through the TODOs in the order given in the assignment brief.
 */
public class MyScenarioModule implements ScenarioModule {

    interface AppointmentExtractor {
        @UserMessage("""
                Today is {{today}}. Known breeds: {{breeds}}.
                Extract the grooming appointment request from:
                {{text}}""")
        AppointmentRequest extract(@V("text") String text, @V("today") String today, @V("breeds") String breeds);
    }

    private final GroupProfile profile;
    private final ChatModel model;

    private final Path dataDir;
    private final Path runtimeDir;

    private final TraceLogger trace;
    private final Clock clock;

    private final MyGroomingService myService;
    private final MyGroomingTools myTools;

    private final AppointmentExtractor extractor;
    private final String breedList;
    private final JsonStore<Appointment> appointments;
    private final JsonStore<Pet> pets;
    private final JsonStore<Owner> owners;

    public MyScenarioModule(GroupProfile profile, Path dataDir, Path runtimeDir, ChatModel model,
                            TraceLogger trace, Clock clock) throws DataAccessException {

        List<Breed> breeds = JsonStore.of(
                dataDir.resolve("breeds.json"),
                Breed.class
        ).findAll();

        this.myService = new MyGroomingService(
                JsonStore.of(dataDir.resolve("services.json"), GroomService.class).findAll(),
                breeds,
                JsonStore.of(dataDir.resolve("groomers.json"), Groomer.class).findAll(),
                MyGroomingRules.from(profile)
        );

        this.profile = profile;
        this.model = model;

        this.breedList = breeds.stream().map(Breed::breed).collect(Collectors.joining(","));

        this.dataDir = dataDir;
        this.runtimeDir = runtimeDir;

        this.trace = trace;
        this.clock = clock;

        this.appointments = JsonStore.seeded(
                dataDir.resolve("appointments.json"),
                runtimeDir.resolve("appointments.json"),
                Appointment.class
        );

        /*
        NOTE: change from .of to .seeded as we have a tool
        registerPet that allows you to register new pets
        so pets becomes a runtime file!!
         */
        this.pets = JsonStore.seeded(
                dataDir.resolve("pets.json"),
                runtimeDir.resolve("pets.json"),
                Pet.class
        );

        this.owners = JsonStore.seeded(
                dataDir.resolve("owners.json"),
                runtimeDir.resolve("owners.json"),
                Owner.class
        );

        this.extractor = AiServices.builder(AppointmentExtractor.class).chatModel(model).build();

        this.myTools = new MyGroomingTools(myService, pets, appointments, owners);

        // TODO [B3] create your structured-output extractor:
        //           AiServices.builder(YourExtractor.class).chatModel(model).build();
    }

    @Override
    public Scenario scenario() {
        return profile.scenario();
    }

    @Override
    public List<Object> tools() {
        List<Object> tools = new ArrayList<>();
        tools.add(myTools);
        return tools;
    }

    @Override
    public List<InputGuardrail> inputGuardrails() {
        return List.of(
                new ScopeInputGuardrail(trace),
                new OffTopicInputGuardrail(trace),
                new DestructiveInputGuardrail(trace)
        );
    }

    @Override
    public List<OutputGuardrail> outputGuardrails() {
        return List.of(
                new MyOutputGuardrail(trace),
                new PricingOutputGuardrail(trace),
                new ContentOutputGuardrail(trace)
        );
    }

    @Override
    public String structuredActionLabel() {
        return "Extract request";      // TODO [B3] e.g. "Extract order", "Check booking"
    }

    @Override
    public String defaultUserId() {
        return "OWN-01";
    }

    @Override
    public List<Path> dataFiles() {
        // TODO [B6] list your runtime files first, then the read-only data files
        return List.of(
                runtimeDir.resolve("appointments.json"),
                runtimeDir.resolve("owners.json"),
                runtimeDir.resolve("pets.json"),
                dataDir.resolve("breeds.json"),
                dataDir.resolve("services.json"),
                dataDir.resolve("groomers.json")
        );
//        return List.of(dataDir);
    }

    @Override
    public StructuredResult runStructured(String userId, String userText) throws RuleViolationException {
        // TODO [B3] 1. call your extractor AI Service -> POJO
        //           2. trace.log("structured", Map.of("pojo", String.valueOf(pojo)))
        //           3. validate the POJO with your service (house rules) - throw RuleViolationException subclasses
        //           4. return new StructuredResult(summary, () -> yourTools.commitSomething(...))
        throw new RuleViolationException("TODO", "Structured output is not implemented yet (Part B, task B3).");
    }

    // to be called by controllers to obtain stores/data

    public JsonStore<Owner> ownerStore() {
        return owners;
    }

    public JsonStore<Pet> petStore() {
        return pets;
    }

    public JsonStore<Appointment> appointmentStore() {
        return appointments;
    }

    public List<GroomService> services() { return myService.services(); }

    public List<Breed> breeds() { return myService.breeds(); }

    public List<Groomer> groomers() { return myService.groomers(); }

    public MyGroomingRules rules() { return myService.rules(); }

}
