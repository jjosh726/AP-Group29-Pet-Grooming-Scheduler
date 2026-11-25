package my.edu.taylors.ap.scenario.mine;

/*
* A new Owner record to store owner related information: ownerId, name, email, phoneNo, password
* Reason for addition both in seed-data and as a new record:
*           - for a new login system
*           - allow new owners to register themselves
*           - allow groomers to easily contact owners with their phoneNo and email
*           - prevent owners from accessing other owners data
* */

public record Owner(
        String ownerId,
        String name,
        String email,
        String phoneNo,
        String password
) { }
