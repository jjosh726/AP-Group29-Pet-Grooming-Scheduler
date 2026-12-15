package my.edu.taylors.ap.scenario;

import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.mine.*;

import java.time.*;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


/**
 * TODO [B1] Unit tests for YOUR service class. The house rules are deterministic Java, so they
 * must be tested WITHOUT the model. Use a fixed Clock for rules that depend on time:
 *
 * <pre>{@code
 * RenewalService s = new RenewalService(books, new RenewalRules(2, 14), at("2026-11-02T15:00"));
 * LocalDate due = s.renew("S2026001", "LB-00412");
 * assertEquals(LocalDate.parse("2026-11-16"), due);
 * }</pre>
 * Minimum for Part B: one test per house rule (K1-K4 / M1-M4 / ...), including the boundary values.
 */
class MyServiceTest {

    static final ZoneId KL = ZoneId.of("Asia/Kuala_Lumpur");

    static Clock at(String isoLocal) {
        return Clock.fixed(LocalDateTime.parse(isoLocal).atZone(KL).toInstant(), KL);
    }

    @Test
    void fixedClockExample() {
        assertEquals(15, LocalDateTime.now(at("2026-11-02T15:00")).getHour());
    }

    private MyGroomingService createService(){

        // create list for grooming services
        List <GroomService> services = List.of(
                new GroomService("BATH", "Bath & Blow-dry", 45, 4000),
                new GroomService("NAIL", "Nail Trim", 15, 1500),
                new GroomService("FULL", "Full Groom", 90, 8500)
        );

        // create list for breeds
        List <Breed> breeds = List.of(
                new Breed("Shih Tzu", "S"),
                new Breed("Pomeranian", "S"),
                new Breed("Maltese", "S"),
                new Breed("Toy Poodle", "S"),
                new Breed("Persian Cat", "S"),
                new Breed("Beagle", "M"),
                new Breed("Corgi", "M"),
                new Breed("Cocker Spaniel", "M"),
                new Breed("Border Collie", "M"),
                new Breed("Golden Retriever", "L"),
                new Breed("Labrador Retriever", "L"),
                new Breed("Siberian Husky", "L"),
                new Breed("German Shepherd", "L"),
                new Breed("Great Dane", "XL"),
                new Breed("Saint Bernard", "XL"),
                new Breed("Newfoundland", "XL")
        );

        // create list for groomers
        List <Groomer> groomers = List.of(
                new Groomer("Mei", "M"),
                new Groomer("Kenji", "L"),
                new Groomer("Farah", "XL")
        );

        // stores house-rule values to parameters (largeFactorTenths, xlFactorTenths, largeSurchargeSen, firstVisitPercent)
        MyGroomingRules rules = new MyGroomingRules(13, 16, 2500, 9);

        return new MyGroomingService(services, breeds, groomers, rules);
    }

    // create list for appointments
    private List<Appointment> createAppointment(){
        return List.of(
                new Appointment("GR-0001", "PET-003", "FULL", "Kenji", "2026-11-07", "10:00", "12:15", 8500, "OWN-02"),
                new Appointment("GR-0002", "PET-005", "BATH", "Mei", "2026-11-07", "09:00", "10:00", 4500, "OWN-02")
        );
    }

    //Test Rule 1: Boundary Case 1 - Exact multiple of 15 (45min)
    @Test void p1MultipleOf15() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Shih Tzu", "BATH", false);
        assertEquals(45, result.minutes());
    }

    //Test Rule 1: Boundary Case 2 - Rounding up (30min)
    @Test void p1RoundUpDuration() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("corgi", "NAIL", false);
        assertEquals(30, result.minutes());
    }

    //Test Rule 1: Boundary Case 3 - Shortest duration (15min)
    @Test void p1ShortestDuration() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Maltese", "NAIL", false);
        assertEquals(15, result.minutes());
    }

    //Test Rule 1: Boundary Case 4 - Longest duration (150min)
    @Test void p1LongestDuration() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Saint Bernard", "FULL", false);
        assertEquals(150, result.minutes());
    }

    //Test Rule 2: Boundary Case 1 - Cheapest without surcharge (RM15)
    @Test void p2CheapestWithoutSurcharge() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Corgi", "NAIL", false);
        assertEquals(0, result.surchargeSen());
        assertEquals(1500, result.totalSen());
    }

    //Test Rule 2: Boundary Case 2 - Most expensive without surcharge (RM85)
    @Test void p2MostExpensiveWithoutSurcharge() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Persian Cat", "FULL", false);
        assertEquals(0, result.surchargeSen());
        assertEquals(8500, result.totalSen());
    }

    //Test Rule 2: Boundary Case 3 - Cheapest with surcharge (RM40)
    @Test void p2CheapestWithSurcharge() throws RuleViolationException {
        MyGroomingService service = createService();
        Estimate result = service.estimate("Labrador Retriever", "NAIL", false);
        assertEquals(2500, result.surchargeSen());
        assertEquals(4000, result.totalSen());
    }

    //Test Rule 2: Boundary Case 4 - Most expensive with surcharge (RM135)
    @Test void p2MostExpensiveWithSurcharge() throws RuleViolationException {
        MyGroomingService service = createService();
        Estimate result = service.estimate("Great Dane", "FULL", false);
        assertEquals(5000, result.surchargeSen());
        assertEquals(13500, result.totalSen());
    }

    //Test Rule 3: Boundary Case 1 - First visit with discount
    @Test void p3FirstVisitDiscount() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("German Shepherd", "FULL", true);
        assertEquals(765, result.discountSen());
        assertEquals(10235, result.totalSen());
    }

    //Test Rule 3: Boundary Case 2 - Return visit without discount
    @Test void p3ReturnVisitWithoutDiscount() throws RuleViolationException{
        MyGroomingService service = createService();
        Estimate result = service.estimate("Siberian Husky", "FULL", false);
        assertEquals(0, result.discountSen());
        assertEquals(11000, result.totalSen());
    }

    //Test Rule 4: Boundary Case 1 - Start exactly at opening time (09:00)
    @Test void p4ExactlyAtOpeningTime() throws RuleViolationException{
        MyGroomingService service = createService();
        Groomer result = service.assignGroomer("S", LocalDate.parse("2026-11-07"), LocalTime.parse("09:00"), 15, List.of());
        assertEquals("Mei", result.name());
    }

    //Test Rule 4: Boundary Case 2 - Ends exactly at closing time (18:00)
    @Test void p4ExactlyAtClosingTime() throws RuleViolationException{
        MyGroomingService service = createService();
        Groomer result = service.assignGroomer("S", LocalDate.parse("2026-11-07"), LocalTime.parse("17:45"), 15, List.of());
        assertEquals("Mei", result.name());
    }

    //Test Rule 4: Boundary Case 3 - Ends after closing time (18:10)
    @Test void p4AfterClosingTime() throws RuleViolationException{
        MyGroomingService service = createService();
        assertThrows(MyGroomingExceptions.SlotNotAvailableException.class,()-> {
                    service.assignGroomer("S", LocalDate.parse("2026-11-07"), LocalTime.parse("17:55"), 15, List.of());
        });
    }

    //Test Rule 4: Additional Case 1 - XL-sized pet breed starts exactly at 09:00
    @Test void p4XLAtOpeningTime() throws RuleViolationException{
        MyGroomingService service = createService();
        Groomer result = service.assignGroomer("XL", LocalDate.parse("2026-11-07"), LocalTime.parse("09:00"), 150, List.of());
        assertEquals("Farah", result.name());
    }

    //Test Rule 4: Additional Case 2 - XL-sized pet breed starts after 09:00
    @Test void p4XLAfterOpeningTime() throws RuleViolationException{
        MyGroomingService service = createService();
        assertThrows(MyGroomingExceptions.SlotNotAvailableException.class, ()-> {
            service.assignGroomer("XL", LocalDate.parse("2026-11-07"), LocalTime.parse("09:01"), 150, List.of());
        });
    }

    //Test Rule 4: Additional Case 3 - Overlapping appointment
    @Test void p4OverlappingAppointment() throws RuleViolationException{
        MyGroomingService service = createService();
        Groomer result = service.assignGroomer("S", LocalDate.parse("2026-11-07"), LocalTime.parse("09:30"), 15, createAppointment());
        assertEquals("Kenji", result.name());
    }

    //Test Rule 4: Additional Case 4 - Back-to-back appointment
    @Test void p4BackToBackAppointment() throws RuleViolationException{
        MyGroomingService service = createService();
        Groomer result = service.assignGroomer("S", LocalDate.parse("2026-11-07"), LocalTime.parse("10:00"), 15, createAppointment());
        assertEquals("Mei", result.name());
    }

    // B7.1: the extractor returned the service NAME ("Full groom") instead of the CODE ("FULL")
    @Test void serviceCodeFromCode() {
        assertEquals("FULL", MyScenarioModule.resolveServiceCode("FULL", createService().services()));
    }

    @Test void serviceCodeFromName() {
        assertEquals("FULL", MyScenarioModule.resolveServiceCode("Full Groom", createService().services()));
    }

    @Test void serviceCodeIgnoresCaseAndSpaces() {
        assertEquals("FULL", MyScenarioModule.resolveServiceCode("  full groom ", createService().services()));
    }

    @Test void serviceCodeFromNameWithSymbol() {
        assertEquals("BATH", MyScenarioModule.resolveServiceCode("bath & blow-dry", createService().services()));
    }

    @Test void serviceCodeUnknownReturnsNull() {
        assertNull(MyScenarioModule.resolveServiceCode("Hair dye", createService().services()));
    }

    @Test void serviceCodeNullReturnsNull() {
        assertNull(MyScenarioModule.resolveServiceCode(null, createService().services()));
    }
}
