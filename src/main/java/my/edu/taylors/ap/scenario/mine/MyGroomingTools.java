package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.data.JsonStore;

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

    @Tool("List all grooming services with codes, base duration and base price.")
    public String listServices() {

    }

    /* ESTIMATE DURATION AND PRICE */
    @Tool("Estimate duration and price for a breed and service. Use firstVisit=true for new pets.")
    public String estimate() {

    }

    /* APPOINTMENT CRUD */
    @Tool("Book a grooming appointment for one of the current owner's pets. Returns the appointment ID.")
    public String bookAppointment() {

    }

    @Tool("Cancel an already booked grooming appointment for one of the current owner's pets.")
    public String cancelAppointment() {

    }

    @Tool("Reschedule (change the start and end time) of an already booked appointment for one of the current owner's pets.")
    public String rescheduleAppointment() {

    }

    @Tool("List already booked appointments for all of the current owner's pets.")
    public String myAppointments() {

    }

    /* CHECK BOOKING AVAILABILITY WITHOUT SAVING */
    @Tool("Check whether a groomer has no appointments in the given timeframe and is available for an appointment.")
    public String checkAvailability() {

    }

    /* PET RELATED ACTIONS */
    @Tool("Register a new pet for the current owner.")
    public String registerPet() {

    }

    @Tool("List the current owner's registered pets.")
    public String myPets() {

    }
}
