package my.edu.taylors.ap.scenario.mine;

public record Pet(
        String petId,
        String name,
        String breed,
        String ownerId,
        int visits
) {
}
