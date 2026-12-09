package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.DateTimes;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class MyGroomingTools {
    private final MyGroomingService service;
    private final JsonStore<Pet> pets;
    private final JsonStore<Appointment> appointments;
    private final JsonStore<Owner> owners;

    public MyGroomingTools(MyGroomingService service, JsonStore<Pet> pets, JsonStore<Appointment> appointments, JsonStore<Owner> owners) {
        this.service = service;
        this.pets = pets;
        this.appointments = appointments;
        this.owners = owners;
    }

    @Tool("List every grooming service with its code, base minutes and base price in RM. Use this whenever the owner asks what services or prices are offered. Give the codes and prices exactly as returned.")
    public String listServices() {
        List<GroomService> groomServiceList = service.services();

        String groomServiceString = "";
        for (GroomService gs : groomServiceList) {
            // if there's already at least one prev. service listed
            // move to the next line
            if (!groomServiceString.isEmpty()) groomServiceString += "\n";
            groomServiceString += gs.code() + " " + gs.name() + " " + gs.baseMinutes() + " min, from " + Money.rm(gs.basePriceSen());
        }

        return groomServiceString;
    }

    /*
    * Estimate the duration and price for a specific breed and service.
    *
    * NOTE: this does not take into account the owner, or the owners pets
    * so the new tool quote functionally does the same as estimate
    * except quote takes into account the ownerId and their corresponding pets.
    *  */
    @Tool("Estimate duration and price for a breed and service. The owner's prompt gives the name of the breed and the service, NOT the pet name.")
    public String estimate(
            @P("breed exactly as in our table, e.g Golden Retriever") String breed,
            @P("service code, e.g. FULL") String serviceCode,
            @P("true if this is pet's first visit") boolean firstVisit
    ) throws RuleViolationException {
        return service.estimate(breed, serviceCode, firstVisit).describe();
    }


    /*
    * Estimate the duration and price for a specific pet and service.
    *
    * Automatically retrieves the pets breed and visit count (to check for the P3 discount) to obtain the estimate.
    * Returns the estimate description.
    * */
    @Tool("Quote the duration and price of a grooming service for one of the current owner's already registered pets. The owner's prompt gives either the pet's name or ID, and requests for the price of a service. Use firstVisit=true for new pets. ")
    public String quote(
            @ToolMemoryId String ownerId,
            @P("the pet name or id, e.g. MOCHI or PET-001") String petNameOrId,
            @P("service code, e.g. FULL") String serviceCode
    ) throws RuleViolationException, DataAccessException {
        Pet myPet = service.findOwnPet(ownerId, petNameOrId, pets.findAll());

        // check if first visit
        boolean firstVisit = myPet.visits() == 0;
        return service.estimate(myPet.breed(), serviceCode, firstVisit).describe();
    }

    /* APPOINTMENT CRUD */

    /*
    * bookAppointment tool.
    * it takes in the owners id from ToolMemoryId, either the pet name or id,S
    * a serviceCode, date and start time.
    * */
    @Tool("""
    Book a grooming appointment for one of the current owner's pets.
    Only use the exact appointment details approved by the customer.
    If a booking fails due to a rule violation, do not retry
    with a different date, time, pet or service.
    Explain the restriction and wait for explicit customer approval
    before attempting another booking with modified details.
    Returns the confirmed appointment booking information.
    """)
    public String bookAppointment(
            @ToolMemoryId String ownerId,
            @P("pet name (e.g. Mochi) or pet ID (e.g. PET-003)") String petNameOrId,
            @P("service code (e.g. FULL)") String serviceCode,
            @P("date in the format yyyy-MM-dd") String date,
            @P("start time for service in the format HH:mm") String startTime
    ) throws RuleViolationException, DataAccessException {
        Pet myPet = service.findOwnPet(ownerId, petNameOrId, pets.findAll());
        Estimate est = service.estimate(myPet.breed(), serviceCode, myPet.visits() == 0);

        LocalDate d = DateTimes.parseDate(date);
        LocalTime t = DateTimes.parseTime(startTime);

        List<Appointment> allAppointments = appointments.findAll();

        // assignGroomer makes sure that
        // 1. no overlapping appointments for same groomer
        // 2. startTime is after or starting at 09:00
        // 3. endTime is before or ending at 18:00
        // 4. XL dogs start at 09:00
        // otherwise it throws SlotNotAvailableException
        Groomer assignedGroomer = service.assignGroomer(est.size(), d, t, est.minutes(), allAppointments);

        Appointment newAppointment = new Appointment(
                String.format("GR-%04d", allAppointments.size() + 1), // appointmentId
                myPet.petId(), // petId
                est.serviceCode(), // serviceCode
                assignedGroomer.name(), // groomer name
                d.toString(), // date
                t.toString(), // start
                t.plusMinutes(est.minutes()).toString(), // end
                est.totalSen(), // priceSen
                ownerId // ownerId
        );

        appointments.append(newAppointment);

        return "Appointment " + newAppointment.appointmentId() + " booked with " + newAppointment.groomer() + " on " + newAppointment.date() + " " + newAppointment.start() + " - " + newAppointment.end() + ". Price " + Money.rm(newAppointment.priceSen()) + ".";
    }

    @Tool("Cancel an already booked grooming appointment for one of the current owner's pets.")
    public String cancelAppointment(
            @ToolMemoryId String ownerId,
            @P("appointment ID (e.g. GR-003)") String appointmentId
    ) throws RuleViolationException, DataAccessException {
        List<Appointment> allAppointments = appointments.findAll();

        Appointment targetAppointment = service.findOwnAppointment(ownerId, appointmentId, allAppointments);

        // save to the appointment JsonStore WITHOUT the targetAppointment as it needs to be cancelled
        List<Appointment> remainingAppointments = new ArrayList<>();
        for (Appointment a : allAppointments) {
            if (!a.appointmentId().equalsIgnoreCase(targetAppointment.appointmentId())) {
                remainingAppointments.add(a);
            }
        }

        appointments.saveAll(remainingAppointments);

        // return a confirmation message to the owner that their appointment is getting cancelled
        return "Cancelled " + targetAppointment.appointmentId() + " (" + targetAppointment.petId() + " for " + targetAppointment.serviceCode() + " booked with " + targetAppointment.groomer() + " on " + targetAppointment.date() + " " + targetAppointment.start() + " - " + targetAppointment.end() + ". Price " + Money.rm(targetAppointment.priceSen()) + ").";
    }

    @Tool("Reschedule (change the start and end time) of an already booked appointment for one of the current owner's pets.")
    public String rescheduleAppointment(
            @ToolMemoryId String ownerId,
            @P("appointment ID (e.g. GR-0003)") String appointmentId,
            @P("new date in the format yyyy-MM-dd") String newDate,
            @P("new start time for service in the format HH:mm") String newStartTime
    ) throws RuleViolationException, DataAccessException {

        List<Appointment> allAppointments = appointments.findAll();
        List<Pet> allPets = pets.findAll();

        Appointment targetAppointment = service.findOwnAppointment(ownerId, appointmentId, allAppointments);

        LocalDate d = DateTimes.parseDate(newDate);
        LocalTime t = DateTimes.parseTime(newStartTime);

        Appointment rescheduledAppointment = service.reschedule(targetAppointment, d, t, allAppointments, allPets);

        List<Appointment> updatedAppointments = new ArrayList<>();
        for (Appointment a : allAppointments) {
            if (a.appointmentId().equalsIgnoreCase(rescheduledAppointment.appointmentId())) {
                // add the rescheduled appointment instead of the old one
                updatedAppointments.add(rescheduledAppointment);
            } else {
                // otherwise, add the original unrelated appointments
                updatedAppointments.add(a);
            }
        }

        appointments.saveAll(updatedAppointments);

        return "Rescheduled " + rescheduledAppointment.appointmentId() + " to " + rescheduledAppointment.date() + " " + rescheduledAppointment.start() + "-" + rescheduledAppointment.end() + " with " + rescheduledAppointment.groomer() + ".";
    }

    @Tool("List already booked appointments for all of the current owner's pets.")
    public String myAppointments(@ToolMemoryId String ownerId) throws DataAccessException {
        List<Appointment> myAppointmentsList = new ArrayList<>();

        for (Appointment a : appointments.findAll()) {
            if (a.ownerId().equalsIgnoreCase(ownerId)) {
                myAppointmentsList.add(a);
            }
        }

        if (myAppointmentsList.isEmpty()) return "You have no booked appointments.";
        else {
            String myAppointmentsString = "";
            for (Appointment a : myAppointmentsList) {
                if (!myAppointmentsString.isEmpty()) myAppointmentsString += "\n";
                myAppointmentsString += a.appointmentId() + " " + a.petId() + " " + a.serviceCode() + " on " + a.date() + " " + a.start() + " - " + a.end() + " with " + a.groomer() + ", " + Money.rm(a.priceSen());
            }

            return myAppointmentsString;
        }
    }

    /* CHECK BOOKING AVAILABILITY WITHOUT SAVING */
    @Tool("Check whether a groomer has no appointments in the given timeframe and is available for an appointment.")
    public String checkAvailability(
            @ToolMemoryId String ownerId,
            @P("pet name (e.g. Mochi) or pet ID (e.g. PET-003)") String petNameOrId,
            @P("service code (e.g. FULL)") String serviceCode,
            @P("date in the format yyyy-MM-dd") String date,
            @P("start time for service in the format HH:mm") String startTime)
            throws RuleViolationException, DataAccessException {

        Pet myPet = service.findOwnPet(ownerId, petNameOrId, pets.findAll());

        Estimate est = service.estimate(
                myPet.breed(), serviceCode, myPet.visits() == 0);

        LocalDate d = DateTimes.parseDate(date);
        LocalTime t = DateTimes.parseTime(startTime);

        List<Appointment> allAppointments = appointments.findAll();

        // Check whether a suitable groomer is available
        Groomer assignedGroomer = service.assignGroomer(
                est.size(), d, t, est.minutes(), allAppointments);

        // Calculate the ending time
        LocalTime endTime = t.plusMinutes(est.minutes());

        // Return availability without saving an appointment
        return "Status: AVAILABLE"
                + "\nPet: " + myPet.name()
                + "\nService: " + est.serviceCode()
                + "\nGroomer: " + assignedGroomer.name()
                + "\nDate: " + d
                + "\nStart Time: " + t
                + "\nEnd Time: " + endTime
                + "\nDuration: " + est.minutes() + " minutes"
                + "\nEstimated Price: " + Money.rm(est.totalSen())
                + "\nNo appointment has been booked.";
    }

    /* PET RELATED ACTIONS */
    @Tool("Register a new pet for the current owner.")
    public String registerPet(
            @P ("name of the pet") String name,
            @P ("breed of the pet") String breed,
            @ToolMemoryId String ownerId
    ) throws RuleViolationException, DataAccessException {

        /* Checks whether the owner ID is missing or blank. */
        if(ownerId == null || ownerId.isBlank()){
            return "Owner ID is missing.";
        }
        /* Checks whether the pet's name is missing or blank. */
        if(name == null || name.isBlank()){
            return "Pet name is missing.";
        }
        /* Checks whether the pet breed is missing or blank. */
        if(breed == null || breed.isBlank()){
            return "Pet breed is missing.";
        }

            /* Looks for the breed inside breeds.json file. */
            service.sizeOf(breed);

            /* Looks for matching owner records in owners.json. */
            if(owners.findWhere(o -> o.ownerId().equalsIgnoreCase(ownerId)).isEmpty()){
                return "Owner is not found.";
            }

            /* Retrieves all existing pet records. */
            List<Pet> allPets = pets.findAll();
            /*  Stores the highest existing pet ID number. */
            int lastId = 0;

            /* Loops through existing pet records. */
            for(Pet p : allPets){
                String id = p.petId();

                /* Extracts the numerical part of the pet ID. */
                int num = Integer.parseInt(id.substring(4));

                /* Updates lastId if a higher ID number is found. */
                if(num > lastId){
                    lastId = num;
                }
            }

            /* Generates a new pet ID.  */
            String newPetId = String.format("PET-%03d", lastId + 1);

            /* Creates a new pet record. */
            Pet newPet = new Pet(newPetId, name.trim(), breed.trim(), ownerId, 0);

            /* Saves the new pet record inside the JSON file. */
            pets.append(newPet);

            /* Returns a successful registration message. */
            return "Pet " + name.trim() + " has  been successfully registered with ID " + newPetId + ".";
    }


    @Tool("List the current owner's registered pets.")
    public String myPets(@ToolMemoryId String ownerId) throws DataAccessException {
        List<Pet> myPetsList = new ArrayList<>();

        for (Pet p : pets.findAll()) {
            if (p.ownerId().equalsIgnoreCase(ownerId)) {
                myPetsList.add(p);
            }
        }

        if (myPetsList.isEmpty()) return "You have no registered pets.";
        else {
            String myPetsString = "";

            for (Pet p : myPetsList) {
                if (!myPetsString.isEmpty()) myPetsString += "\n";

                myPetsString += p.petId() + " " + p.name() + " (" + p.breed() + ", " + p.visits() + " previous visits)";
            }

            return myPetsString;
        }
    }
}