package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;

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
    public String registerPet(String name, String breed, @ToolMemoryId String ownerId) {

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

        try{
            /* Looks for the breed inside breeds.json file. */
            service.sizeOf(breed);
        }
        /* Handles the exception if breed is not found. */
        catch(MyGroomingExceptions.BreedNotFoundException e){
            /* Returns error message. */
            return e.getMessage();
        }

        try{
            /* Looks for matching owner records in owners.json. */
            if(owners.findWhere(o -> o.ownerId().equalsIgnoreCase(ownerId)).isEmpty()){
                return "Owner is not found.";
            }
        }
        /* Handles the exception if owner record cannot be retrieved. */
        catch(DataAccessException e){
            return "Unable to retrieve owner information";
        }

        try{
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
            return "Pet " + name.trim() + " has been successfully registered with ID " + newPetId + ".";
        }
        /* Handles errors when retrieving or saving pet information. */
        catch(DataAccessException e){
            return "Unable to retrieve or save pet information";
        }

    }

    @Tool("List the current owner's registered pets.")
    public String myPets() {

    }
}
