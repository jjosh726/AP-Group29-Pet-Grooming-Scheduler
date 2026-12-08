package my.edu.taylors.ap.scenario.mine;

import java.util.List;
import my.edu.taylors.ap.scenario.mine.MyAccountExceptions.InvalidRegistrationException;
import my.edu.taylors.ap.scenario.mine.MyAccountExceptions.InvalidLoginException;
import my.edu.taylors.ap.scenario.mine.MyAccountExceptions.DuplicateEmailException;
import my.edu.taylors.ap.scenario.mine.MyAccountExceptions.DuplicatePhoneNoException;

public class MyAccountService {
    /*
    * The purpose of this class is to serve as a login and registration service for the system.
    *
    * Users will be able to login to their owner accounts, or register for a new account if they are new users.
    *
    * as this is just a prototype demo, passwords are not hashed, and all user data are stored in owners.json.
    * when registering, do not use real passwords.
    * */

    public Owner register(String name, String phoneNo, String email, String password, String confirmPassword,  List<Owner> existingOwners) throws Exception {

        if (name.trim().isEmpty() || phoneNo.trim().isEmpty() || email.trim().isEmpty() || password.trim().isEmpty()) {
            throw new InvalidRegistrationException("Please fill in every field.");
        }

        /*
         * as this is just a prototype demo, passwords are not hashed, and all user data are stored in owners.json.
         * when registering, do not use real passwords.
         */

        // match phone number and email with regex
        if (!phoneNo.matches("[0-9+ -]{7,15}")) {
            throw new InvalidRegistrationException("Phone number is not valid.");
        }
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new InvalidRegistrationException("Email address is not valid.");
        }
        if (!password.equals(confirmPassword)) {
            throw new InvalidRegistrationException("Password and confirm password provided is not the same.");
        }

        // password should be 8 or more characters.
        if (password.length() < 8) {
            throw new InvalidRegistrationException("Password must be at least 8 characters.");
        }

        for (Owner o : existingOwners) {
            if (o.email().equalsIgnoreCase(email.trim())) {
                throw new DuplicateEmailException(email);
            } else if (o.phoneNo().equalsIgnoreCase(phoneNo.trim())) {
                throw new DuplicatePhoneNoException(phoneNo);
            }
        }

        return new Owner(
                nextOwnerId(existingOwners),
                name.trim(),
                phoneNo.trim(),
                email.trim(),
                password
        );
    }

    public Owner login(String email, String password, List<Owner> existingOwners) throws Exception {
        if (email == null || password == null ) {
            throw new InvalidLoginException();
        }

        // in an official public facing system, the password would be hashed
        for (Owner o : existingOwners) {
            if (o.email().equalsIgnoreCase(email.trim()) && o.password().equalsIgnoreCase(password)) {
                return o;
            }
        }

        throw new InvalidLoginException();
    }

    public String nextOwnerId(List<Owner> existingOwners) {
        return String.format("OWN-%02d", existingOwners.size() + 1);
    }

    public Owner editUserAccount(Owner current, String name, String phoneNo, String email,
                                 List<Owner> existingOwners) throws Exception {

        if (name.trim().isEmpty() || phoneNo.trim().isEmpty() || email.trim().isEmpty()) {
            throw new InvalidRegistrationException("Please fill in every field.");
        }
        if (!phoneNo.matches("[0-9+ -]{7,15}")) {
            throw new InvalidRegistrationException("Phone number is not valid.");
        }
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new InvalidRegistrationException("Email address is not valid.");
        }

        // duplicate checks must skip the owner being edited, or saving without changes would fail
        for (Owner o : existingOwners) {
            if (o.ownerId().equalsIgnoreCase(current.ownerId())) {
                continue;
            }
            if (o.email().equalsIgnoreCase(email.trim())) {
                throw new DuplicateEmailException(email);
            } else if (o.phoneNo().equalsIgnoreCase(phoneNo.trim())) {
                throw new DuplicatePhoneNoException(phoneNo);
            }
        }

        // same id and password, new name/phone/email
        return new Owner(
                current.ownerId(),
                name.trim(),
                phoneNo.trim(),
                email.trim(),
                current.password()
        );
    }
}
