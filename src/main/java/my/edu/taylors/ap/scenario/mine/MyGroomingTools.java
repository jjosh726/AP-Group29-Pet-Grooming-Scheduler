package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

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
    @Tool("Estimate duration and price for a breed and service. Use firstVisit=true for new pets. The owner's prompt gives the name of the breed and the service, NOT the pet name.")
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
    @Tool("Quote the duration and price of a grooming service for one of the current owner's already registered pets. The owner's prompt gives either the pet's name or ID, and requests for the price of a service. ")
    public String quote(
            @ToolMemoryId String ownerId,
            @P("the pet name or id, e.g. MOCHI or PET-001") String petNameOrId,
            @P("service code, e.g. FULL") String serviceCode
    ) throws RuleViolationException, DataAccessException {
        Pet matchingPet = null;

        for (Pet p : pets.findAll()) {
            if (p.ownerId().equalsIgnoreCase(ownerId)
                    && (p.name().equalsIgnoreCase(petNameOrId) || p.petId().equalsIgnoreCase(petNameOrId))) {
                matchingPet = p;
                break;
            }
        }

        // check if first visit
        boolean firstVisit = matchingPet.visits() == 0;
        return service.estimate(matchingPet.breed(), serviceCode, firstVisit).describe();
    }

    /* APPOINTMENT CRUD */
    @Tool("Book a grooming appointment for one of the current owner's pets. Returns the appointment ID.")
    public String bookAppointment() {
        return "-";
    }

    @Tool("Cancel an already booked grooming appointment for one of the current owner's pets.")
    public String cancelAppointment() {
        return "-";
    }

    @Tool("Reschedule (change the start and end time) of an already booked appointment for one of the current owner's pets.")
    public String rescheduleAppointment() {
        return "-";
    }

    @Tool("List already booked appointments for all of the current owner's pets.")
    public String myAppointments() {
        return "-";
    }

    /* CHECK BOOKING AVAILABILITY WITHOUT SAVING */
    @Tool("Check whether a groomer has no appointments in the given timeframe and is available for an appointment.")
    public String checkAvailability() {
        return "-";
    }

    /* PET RELATED ACTIONS */
    @Tool("Register a new pet for the current owner.")
    public String registerPet() {
        return "-";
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
