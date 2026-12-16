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
import my.edu.taylors.ap.guardrail.ReceiptGuardrail;
import my.edu.taylors.ap.guardrail.ScopeInputGuardrail;
import my.edu.taylors.ap.scenario.common.*;
import my.edu.taylors.ap.trace.TraceLogger;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.*;
import my.edu.taylors.ap.guardrail.RegistrationConfirmationGuardrail;

import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Your scenario's wiring. The application calls these methods; everything scenario-specific
 * is created here. Work through the TODOs in the order given in the assignment brief.
 */
public class MyScenarioModule implements ScenarioModule {

    interface AppointmentExtractor {
        @UserMessage("""
                Today is {{today}}. Known breeds: {{breeds}}.
                Services (code = name): {{services}}
                Extract the grooming appointment request from:
                {{text}}""")
        AppointmentRequest extract(@V("text") String text, @V("today") String today, @V("breeds") String breeds, @V("services") String services);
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
    private final String serviceList;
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
        this.serviceList = services().stream().map(s -> s.code() + " = " + s.name()).collect(Collectors.joining(","));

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
                new ContentOutputGuardrail(trace),
                new RegistrationConfirmationGuardrail(trace),
                new ReceiptGuardrail(trace)
        );
    }

    @Override
    public String structuredActionLabel() {
        return "Create Grooming Appointment";
    }

    @Override
    public String defaultUserId() {
        return "OWN-01";
    }

    @Override
    public List<Path> dataFiles() {
        return List.of(
                runtimeDir.resolve("appointments.json"),
                runtimeDir.resolve("owners.json"),
                runtimeDir.resolve("pets.json"),
                dataDir.resolve("breeds.json"),
                dataDir.resolve("services.json"),
                dataDir.resolve("groomers.json")
        );
    }

    @Override
    public StructuredResult runStructured(String userId, String userText) throws RuleViolationException {
        // create the appointment request object by calling extract and passing in the
        // userText, the time now with the timezone from clock and the breedlist
        AppointmentRequest req = extractor.extract(userText, LocalDate.now(clock).toString(), breedList, serviceList);

        // log it in the trace and pass in the request object
        trace.log("structured", Map.of("pojo", String.valueOf(req)));

        try {

            // mark any values as ambiguous (aka the user prompt didnt include it)
            List<String> missingAppointmentParams = new ArrayList<>();
            if (req.petNameOrId() == null) missingAppointmentParams.add("which pet");
            if (req.serviceCode() == null) missingAppointmentParams.add("which service");

            LocalDate date = resolveDate(req);
            if (date == null) missingAppointmentParams.add("the date");
            if (req.startTime() == null) missingAppointmentParams.add("when to start");

            // if there are missing parameters, throw ruleViolationException which will be interpreted by the ai
            if (!missingAppointmentParams.isEmpty()) {
                throw new RuleViolationException("NEED_INFO", "I still need " + String.join(", ", missingAppointmentParams) + ".");
            }


            // check against house rules

            // check if pet exists
            Pet pet = myService.findOwnPet(userId, req.petNameOrId(), pets.findAll());

            // match the service code to the fully written name
            String code = resolveServiceCode(req.serviceCode(), myService.services());
            if (code == null) throw new GroomServiceNotFoundException(req.serviceCode());

            /*
            *   P1 (check duration)
            *   P2 (calculate surcharge)
            *   P3 (calculate discount on first visit)
            * */
            Estimate est = myService.estimate(pet.breed(), req.serviceCode(), pet.visits() == 0);


            // reject dates in the past
            if (date.isBefore(LocalDate.now(clock)))
                throw new RuleViolationException("DATE", "That date has already passed. Please give a future date.");

            LocalTime time = DateTimes.parseTime(req.startTime());

            // check if groomer available, XL pets
            Groomer groomer = myService.assignGroomer(est.size(), date, time, est.minutes(), appointments.findAll());

            LocalTime end = time.plusMinutes(est.minutes());

            // create the summary
            String summary = "Pet: " + pet.name() + " (" + pet.petId() + ")\n"
                    + "Service: " + est.serviceCode() + "\n"
                    + "Date: " + date.getDayOfWeek() + ", " + date + "\n"
                    + "Time: " + time + " - " + end + " (" + est.minutes() + " min)\n"
                    + "Groomer: " + groomer.name() + "\n"
                    + "\n"
                    + "Base price: " + Money.rm(est.basePriceSen()) + "\n"
                    + "Size surcharge (" + est.size() + "): " + Money.rm(est.surchargeSen()) + "\n"
                    + "First-visit discount: -" + Money.rm(est.discountSen()) + "\n"
                    + "Total: " + Money.rm(est.totalSen());

            // return the new structured result, that calls book appointment from tools
            return new StructuredResult(
                    summary,
                    () -> myTools.bookAppointment(userId, pet.petId(), est.serviceCode(), date.toString(), time.toString())
            );

        } catch (DataAccessException e) {
            throw new RuleViolationException("DATA", "Could not read data: " + e.getMessage());
        }
    }

    public static String resolveServiceCode(String given, List<GroomService> services) {
        if (given == null) return null;
        String wanted = given.trim();
        for (GroomService s : services) {
            if (s.code().equalsIgnoreCase(wanted) || s.name().equalsIgnoreCase(wanted)) {
                return s.code();
            }
        }
        return null;
    }

    private LocalDate resolveDate(AppointmentRequest req) throws RuleViolationException {
        LocalDate today = LocalDate.now(clock);

        if ("TODAY".equalsIgnoreCase(req.relativeDay()))    return today;
        if ("TOMORROW".equalsIgnoreCase(req.relativeDay())) return today.plusDays(1);

        if (req.weekday() != null) {
            try {
                DayOfWeek dow = DayOfWeek.valueOf(req.weekday().trim().toUpperCase());
                // get the correct timing by looping through the current weekday and adding until it reaches the intended day
                // so for example if the users prompt asks for "next thursday"
                // it will keep adding the dates until it reaches the correct date

                // start from tomorrow
                LocalDate day = today.plusDays(1);
                while (day.getDayOfWeek() != dow) {
                    // keep stepping forward until the weekday matches
                    day = day.plusDays(1);
                }
                return day;
            } catch (IllegalArgumentException e) {
                //  model gave something that isn't a weekday, so treat as missing
                return null;
            }
        }

        if (req.date() != null) return DateTimes.parseDate(req.date());

        return null;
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
