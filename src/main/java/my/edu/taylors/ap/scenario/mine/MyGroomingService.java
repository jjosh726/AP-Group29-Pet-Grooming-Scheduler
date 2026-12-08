package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.GroomServiceNotFoundException;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.BreedNotFoundException;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.SlotNotAvailableException;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.PetNotFoundException;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.AppointmentNotFoundException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class MyGroomingService {

    private final List<GroomService> services;
    private final List<Breed> breeds;
    private final List<Groomer> groomers;
    private final MyGroomingRules rules;

    public MyGroomingService(
            List<GroomService> services,
            List<Breed> breeds,
            List<Groomer> groomers,
            MyGroomingRules rules
    ) {
        this.services = List.copyOf(services);
        this.breeds = List.copyOf(breeds);
        this.groomers = List.copyOf(groomers);
        this.rules = rules;
    }

    public List<GroomService> services() {
        return services;
    }

    public List<Breed> breeds() {
        return breeds;
    }

    public List<Groomer> groomers() {
        return groomers;
    }

    public MyGroomingRules rules() {
        return rules;
    }

    /*
    matches the breed name to size, for example:
    breed: "Shih Tzu" returns: "S"
     */
    public String sizeOf(String breed) throws BreedNotFoundException {
        if (breed == null) throw new BreedNotFoundException(breed);

        String wantedBreed = breed.trim();
        for (Breed b : breeds) {
            if (b.breed().equalsIgnoreCase(wantedBreed)) return b.size();
        }

        // if no breeds found, throw breed not found exception
        throw new BreedNotFoundException(breed);
    }

    public GroomService service(String serviceCode) throws RuleViolationException {
        if (serviceCode == null) throw new GroomServiceNotFoundException(serviceCode);

        String wantedCode = serviceCode.trim();
        for (GroomService s : services) {
            if (s.code().equalsIgnoreCase(wantedCode)) return s;
        }

        // if no matching service found, throw groom service not found exception
        throw new GroomServiceNotFoundException(serviceCode);
    }

    public Estimate estimate(String breed, String serviceCode, boolean firstVisit) throws RuleViolationException {
        String size = sizeOf(breed);
        GroomService groomService = service(serviceCode);

        // P1 Duration: get the duration first x size factor, then round up
        long tenthsOfMinutes = (long) groomService.baseMinutes() * rules.factorTenths(size);
        // rounding up to 15 minutes
        long blocks = tenthsOfMinutes / 150;
        if (tenthsOfMinutes % 150 != 0) blocks += 1;
        int minutes = (int) (blocks * 15);

        // P2 Surcharge
        long surcharge = rules.surchargeSen(size);

        // P3 discount on base price before adding surcharge
        long discount = 0;
        if (firstVisit) {
            discount = Money.percentOf(groomService.basePriceSen(), rules.firstVisitPercent());
        }

        long total = groomService.basePriceSen() + surcharge - discount;

        return new Estimate(
                groomService.code(), size, minutes,
                groomService.basePriceSen(), surcharge, discount,
                total
        );
    }

    public Groomer assignGroomer(String size, LocalDate date, LocalTime start, int minutes, List<Appointment> existing) throws RuleViolationException {
        int startMinute = start.getHour() * 60 + start.getMinute();   // minutes after midnight
        int endMinute = startMinute + minutes;

        // Opening hours
        if (startMinute < MyGroomingRules.OPEN_MINUTE) {
            throw new SlotNotAvailableException("P4", "Appointments must fit between 09:00 and 18:00.");
        }
        if (endMinute > MyGroomingRules.CLOSE_MINUTE) {
            throw new SlotNotAvailableException("P4", "Appointments must fit between 09:00 and 18:00.");
        }

        // XL dogs may only start at 09:00
        if ("XL".equals(size) && startMinute != MyGroomingRules.OPEN_MINUTE) {
            throw new SlotNotAvailableException("P4", "XL dogs can only start at 09:00.");
        }

        LocalTime end = start.plusMinutes(minutes);

        // position in the list S, M, L, XL
        int dogSize = MyGroomingRules.SIZES.indexOf(size);
        // Find the first groomer (in file order) who can handle the size and is free
        for (Groomer g : groomers) {
            int groomerLimit = MyGroomingRules.SIZES.indexOf(g.maxSize());
            if (groomerLimit < dogSize) {
                continue;   // this groomer cannot handle a dog this big
            }
            if (isBusy(g, date, start, end, existing)) {
                continue;   // this groomer already has an appointment at this time
            }
            return g;
        }

        throw new SlotNotAvailableException(
            "P4", "No groomer who handles size " + size + " is free at " + start + " on " + date + "."
        );
    }

    /*
    This service works towards finding a pet from a specific owner
    this considers either a pet name or id given by the owner

    utilized by the tools: bookAppointment and quote
     */
    public Pet findOwnPet(String ownerId, String petNameOrId, List<Pet> pets) throws RuleViolationException {
        if (ownerId == null || petNameOrId == null) throw new PetNotFoundException(petNameOrId);
        String wantedPet = petNameOrId.trim();

        for (Pet p : pets) {
            if (p.ownerId().equalsIgnoreCase(ownerId)
                    && (p.name().equalsIgnoreCase(wantedPet) || p.petId().equalsIgnoreCase(wantedPet))) {
                return p;
            }
        }
        throw new PetNotFoundException(petNameOrId);
    }

    public Appointment findOwnAppointment(String ownerId, String appointmentId, List<Appointment> existingAppointments) throws RuleViolationException {
        if (ownerId == null || appointmentId == null) throw new AppointmentNotFoundException(appointmentId);

        String wantedAppointment = appointmentId.trim();
        for (Appointment a : existingAppointments) {
            if (a.appointmentId().equalsIgnoreCase(wantedAppointment) && a.ownerId().equalsIgnoreCase(ownerId)) {
                return a;
            }
        }
        throw new AppointmentNotFoundException(appointmentId);
    }

    public Appointment reschedule(Appointment appointment, LocalDate newDate, LocalTime newStartTime, List<Appointment> existingAppointments, List<Pet> allPets) throws RuleViolationException {
        Pet pet = findOwnPet(appointment.ownerId(), appointment.petId(), allPets);
        String size = sizeOf(pet.breed());

        // service and breed remain the same, so take duration from the old appointment
        LocalTime oldEnd = LocalTime.parse(appointment.end());
        LocalTime oldStart = LocalTime.parse(appointment.start());

        int durationMinutes = (int) ChronoUnit.MINUTES.between(oldStart, oldEnd);

        // provide the list of appointments WITHOUT the current appointment to assignGroomer
        List<Appointment> others = new ArrayList<>();
        for (Appointment a : existingAppointments) {
            if (!a.appointmentId().equalsIgnoreCase(appointment.appointmentId())) {
                others.add(a);
            }
        }

        Groomer groomer = assignGroomer(size, newDate, newStartTime, durationMinutes, others);

        return new Appointment(
                appointment.appointmentId(), // original appointment id
                appointment.petId(), // original pet id
                appointment.serviceCode(), // original service as well
                groomer.name(),
                newDate.toString(),
                newStartTime.toString(),
                newStartTime.plusMinutes(durationMinutes).toString(),
                appointment.priceSen(),
                appointment.ownerId()
        );
    }

    // check if a groomer is busy given a start time and end date
    // by looping through the appointments and checking if it overlaps w/ the groomer
    private boolean isBusy(Groomer g, LocalDate date, LocalTime start, LocalTime end, List<Appointment> existing) {
        for (Appointment a : existing) {
            if (a.overlaps(g.name(), date, start, end)) {
                return true;
            }
        }
        return false;
    }

}
