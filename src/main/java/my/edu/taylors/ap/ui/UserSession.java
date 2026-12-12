package my.edu.taylors.ap.ui;

import javafx.application.Platform;
import my.edu.taylors.ap.AgentRuntime;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.*;

import java.util.ArrayList;
import java.util.List;

// stores all shared data such as the agent runtime, the MyScenarioModule for the file data and the current owner
public class UserSession {

    private final ConversationModel model;
    private final AgentRuntime runtime;
    private Owner currentOwner;
    private Groomer currentGroomer;
    private final MyScenarioModule myModule;

    private Appointment pendingReschedule;

    public UserSession(ConversationModel model, AgentRuntime runtime, MyScenarioModule myModule) {
        this.model = model;
        this.runtime = runtime;
        this.myModule = myModule;

        runtime.trace().addObserver(line -> Platform.runLater(() -> model.addTrace(line)));
    }

    // GETTER METHODS for runtime, owners and currentOwner
    public AgentRuntime getRuntime() {
        return runtime;
    }

    public Owner getCurrentOwner() {
        return currentOwner;
    }

    // SETTER METHODS for setting the current owner and logging out (removing current owner)
    public void setCurrentOwner(Owner owner) {
        this.currentOwner = owner;
        if (owner != null) {
            model.userIdProperty().set(owner.ownerId());
        }
    }

    public Groomer getCurrentGroomer() {
        return currentGroomer;
    }

    public void setCurrentGroomer(Groomer groomer) {
        this.currentGroomer = groomer;
    }

    public void logout() {
        this.currentOwner = null;
        this.currentGroomer = null;
    }

    public ConversationModel getModel() {
        return model;
    }

    // GETTER METHODS for Json Stores (runtime data)
    public JsonStore<Owner> getOwnerStore() {
        return myModule.ownerStore();
    }
    public JsonStore<Appointment> getAppointmentStore() {
        return myModule.appointmentStore();
    }
    public JsonStore<Pet> getPetStore() {
        return myModule.petStore();
    }

    public List<Owner> getOwners() throws DataAccessException {
        return getOwnerStore().findAll();
    }

    public List<Appointment> getMyAppointments() throws DataAccessException {
        List<Appointment> myAppointments = new ArrayList<>();

        for (Appointment appointment : getAppointmentStore().findAll()) {
            if (appointment.ownerId().equalsIgnoreCase(currentOwner.ownerId())) {
                myAppointments.add(appointment);
            }
        }

        return myAppointments;
    }

    public List<Pet> getMyPets() throws DataAccessException {
        List<Pet> myPets = new ArrayList<>();

        for (Pet pet : getPetStore().findAll()) {
            if (pet.ownerId().equalsIgnoreCase(currentOwner.ownerId())) {
                myPets.add(pet);
            }
        }

        return myPets;
    }

    public void setPendingReschedule(Appointment a) { this.pendingReschedule = a; }

    public Appointment takePendingReschedule() {
        Appointment a = pendingReschedule;
        pendingReschedule = null;
        return a;
    }

    public List<GroomService> getServices() { return myModule.services(); }
    public List<Groomer> getGroomers() { return myModule.groomers(); }
    public List<Breed> getBreeds() { return myModule.breeds(); }
    public MyGroomingRules getRules() { return myModule.rules(); }


}
