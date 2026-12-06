package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.scenario.common.RuleViolationException;

public class MyGroomingExceptions {

    public static class BreedNotFoundException extends RuleViolationException {
        public BreedNotFoundException(String breed) {
            super("BREED", "Breed '" + breed + "' is not found within our size table. Please contact a  staff member to add it.");
        }
    }

    public static class GroomServiceNotFoundException extends RuleViolationException {
        public GroomServiceNotFoundException(String code) {
            super("SERVICE", "No grooming service with the given service code '" + code + "' is provided within our grooming services.");
        }
    }

    public static class PetNotFoundException extends RuleViolationException {
        public PetNotFoundException(String petNameOrId) {
            super("PET", "No pet with ID or name '" + petNameOrId + "' is registered to you. Please register the pet.");
        }
    }

    public static class SlotNotAvailableException extends RuleViolationException {
        public SlotNotAvailableException(String ruleId, String detail) {
            super(ruleId, detail);
        }
    }

    public static class AppointmentNotFoundException extends RuleViolationException {
        public AppointmentNotFoundException(String appointmentId) {
            super("APPOINTMENT", "No appointment ID with '" + appointmentId + "' is registered to you. Please create a new appointment.");
        }
    }

    public static class InvalidPetDetailsException extends RuleViolationException {
        public InvalidPetDetailsException(String detail) {
            super("PET", detail);
        }
    }
}
