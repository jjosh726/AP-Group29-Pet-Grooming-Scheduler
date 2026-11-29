package my.edu.taylors.ap.scenario.mine;


public class MyAccountExceptions {

    public static class InvalidRegistrationException extends Exception {
        public InvalidRegistrationException(String message) {
            super(message);
        }
    }

    public static class InvalidLoginException extends Exception {
        public InvalidLoginException() {
            super("Invalid email or password.");
        }
    }

    public static class DuplicateEmailException extends Exception {
        public DuplicateEmailException(String email) {
            super("The email " + email + " has already been taken.");
        }
    }

    public static class DuplicatePhoneNoException extends Exception {
        public DuplicatePhoneNoException(String phoneNo) {
            super("The phone number " + phoneNo + " has already been taken.");
        }
    }

}
