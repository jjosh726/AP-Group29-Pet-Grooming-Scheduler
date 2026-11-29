package my.edu.taylors.ap;

import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.kopitiam.MenuItem;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.Breed;
import my.edu.taylors.ap.scenario.mine.Groomer;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.scenario.mine.GroomService;

class JsonStoreTest {

    /** Any record works; your scenario has its own. */
    record MenuItem(String code, String name, String category, int priceSen, List<String> allergens, boolean available) { }

    @Test
    void roundTripsRecordsThroughJson() throws Exception {
        Path f = Files.createTempDirectory("js").resolve("menu.json");
        JsonStore<MenuItem> store = JsonStore.of(f, MenuItem.class);
        assertTrue(store.findAll().isEmpty());
        store.append(new MenuItem("D01", "Teh Tarik", "DRINK", 280, List.of("dairy"), true));
        store.append(new MenuItem("D02", "Kopi O", "DRINK", 220, List.of(), true));
        List<MenuItem> back = JsonStore.of(f, MenuItem.class).findAll();
        assertEquals(2, back.size());
        assertEquals(new MenuItem("D01", "Teh Tarik", "DRINK", 280, List.of("dairy"), true), back.get(0));
    }

    @Test
    void corruptFileRaisesCheckedException() throws Exception {
        Path f = Files.createTempDirectory("js").resolve("bad.json");
        Files.writeString(f, "[{\"code\": \"D01\", ");
        assertThrows(DataAccessException.class, () -> JsonStore.of(f, MenuItem.class).findAll());
    }

    @Test
    void seededStoreCopiesSeedOnceAndNeverTouchesIt() throws Exception {
        Path dir = Files.createTempDirectory("js");
        Path seed = dir.resolve("seed.json");
        Files.writeString(seed, "[{\"code\":\"D01\",\"name\":\"Teh Tarik\",\"category\":\"DRINK\",\"priceSen\":280,\"allergens\":[],\"available\":true}]");
        JsonStore<MenuItem> live = JsonStore.seeded(seed, dir.resolve("runtime/live.json"), MenuItem.class);
        live.append(new MenuItem("D02", "Kopi O", "DRINK", 220, List.of(), true));
        assertEquals(2, live.findAll().size());
        assertEquals(1, JsonStore.of(seed, MenuItem.class).findAll().size());
    }

    // TODO [A6] test that YOUR scenario's data files parse into YOUR record classes.
    @Test
    void scenarioSeedDataParses() throws Exception {
        assertEquals(4, JsonStore.of(Path.of("scenarios/s4-grooming/data/services.json"), GroomService.class).findAll().size());
        assertEquals(16, JsonStore.of(Path.of("scenarios/s4-grooming/data/breeds.json"), Breed.class).findAll().size());
        assertEquals(3, JsonStore.of(Path.of("scenarios/s4-grooming/data/groomers.json"), Groomer.class).findAll().size());
        assertEquals(3, JsonStore.of(Path.of("scenarios/s4-grooming/data/owners.json"), Owner.class).findAll().size());
        assertEquals(5, JsonStore.of(Path.of("scenarios/s4-grooming/data/pets.json"), Pet.class).findAll().size());
        assertEquals(2, JsonStore.of(Path.of("scenarios/s4-grooming/data/appointments.json"), Appointment.class).findAll().size());
    }
}
