package my.edu.taylors.ap.ui.groomer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.mine.Breed;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.*;

public class PetsAndOwnersController implements Navigable {

    // rows 0-1 are the header + divider in the FXML
    private static final int FIRST_DATA_ROW = 2;
    private static final String[] SIZES = {"S", "M", "L", "XL"};

    @FXML private ScrollPane petsOwnersScroll;
    @FXML private TextField searchField;
    @FXML private MenuButton filterButton;
    @FXML private GridPane petsOwnersGrid;
    @FXML private Label emptyLabel;

    private Navigator navigator;

    private List<Pet> pets = new ArrayList<>();
    private final Map<String, Owner> ownersById = new HashMap<>();
    private final Map<String, String> sizeByBreed = new HashMap<>();

    // filter menu items
    private final Map<String, CheckMenuItem> sizeItems = new LinkedHashMap<>();
    private CheckMenuItem firstVisitItem;

    @Override
    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;

        try {
            pets = new ArrayList<>(navigator.getSession().getPetStore().findAll());
            pets.sort(Comparator.comparing(Pet::petId, String.CASE_INSENSITIVE_ORDER));

            for (Owner o : navigator.getSession().getOwners()) {
                ownersById.put(o.ownerId().toLowerCase(), o);
            }
            for (Breed b : navigator.getSession().getBreeds()) {
                sizeByBreed.put(b.breed().toLowerCase(), b.size());
            }
        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }

        buildFilterMenu();
        searchField.textProperty().addListener((obs, oldText, newText) -> applyFilters());

        applyFilters();

        // animations last, after all the logic
        playEntranceAnimation();
    }

    // ---------------------------------------------------
    // FILTER MENU
    // ---------------------------------------------------

    private void buildFilterMenu() {
        filterButton.getItems().clear();
        sizeItems.clear();

        for (String size : SIZES) {
            CheckMenuItem item = new CheckMenuItem("Size " + size);
            item.setOnAction(e -> applyFilters());
            sizeItems.put(size, item);
            filterButton.getItems().add(item);
        }

        filterButton.getItems().add(new SeparatorMenuItem());

        firstVisitItem = new CheckMenuItem("First visit only (0 visits)");
        firstVisitItem.setOnAction(e -> applyFilters());
        filterButton.getItems().add(firstVisitItem);

        filterButton.getItems().add(new SeparatorMenuItem());

        MenuItem clear = new MenuItem("Clear filters");
        clear.setOnAction(e -> {
            sizeItems.values().forEach(i -> i.setSelected(false));
            firstVisitItem.setSelected(false);
            applyFilters();
        });
        filterButton.getItems().add(clear);
    }

    // ---------------------------------------------------
    // SEARCH + FILTER
    // ---------------------------------------------------

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        Set<String> wantedSizes = new HashSet<>();
        for (Map.Entry<String, CheckMenuItem> e : sizeItems.entrySet()) {
            if (e.getValue().isSelected()) wantedSizes.add(e.getKey());
        }
        boolean firstVisitOnly = firstVisitItem != null && firstVisitItem.isSelected();

        // button label shows how many filters are on
        int active = wantedSizes.size() + (firstVisitOnly ? 1 : 0);
        filterButton.setText(active == 0 ? "Filters" : "Filters (" + active + ")");

        List<Pet> matches = new ArrayList<>();
        for (Pet pet : pets) {
            String size = sizeOf(pet);
            Owner owner = ownersById.get(pet.ownerId().toLowerCase());

            if (!wantedSizes.isEmpty() && !wantedSizes.contains(size)) continue;
            if (firstVisitOnly && pet.visits() != 0) continue;

            if (!query.isEmpty()) {
                String haystack = String.join(" ",
                        pet.petId(), pet.name(), pet.breed(), size,
                        String.valueOf(pet.visits()),
                        pet.ownerId(),
                        owner == null ? "" : owner.name(),
                        owner == null ? "" : owner.email(),
                        owner == null ? "" : owner.phoneNo()
                ).toLowerCase();
                if (!haystack.contains(query)) continue;
            }

            matches.add(pet);
        }

        renderRows(matches);
    }

    // ---------------------------------------------------
    // TABLE
    // ---------------------------------------------------

    private void renderRows(List<Pet> rows) {
        // remove every data row but keep the header (rows 0-1)
        petsOwnersGrid.getChildren().removeIf(node -> {
            Integer r = GridPane.getRowIndex(node);
            return r != null && r >= FIRST_DATA_ROW;
        });

        int row = FIRST_DATA_ROW;
        for (Pet pet : rows) {
            Owner owner = ownersById.get(pet.ownerId().toLowerCase());

            String[] cells = {
                    pet.petId(),
                    pet.name(),
                    pet.breed(),
                    sizeOf(pet),
                    String.valueOf(pet.visits()),
                    pet.ownerId(),
                    owner == null ? "-" : owner.name(),
                    owner == null ? "-" : owner.email(),
                    owner == null ? "-" : owner.phoneNo()
            };

            for (int col = 0; col < cells.length; col++) {
                Label cell = new Label(cells[col]);
                cell.getStyleClass().add("table-cell");
                cell.setMinHeight(30);
                cell.setMaxWidth(Double.MAX_VALUE);
                petsOwnersGrid.add(cell, col, row);
            }

            Separator line = new Separator();
            line.getStyleClass().add("table-line");
            petsOwnersGrid.add(line, 0, row + 1, cells.length, 1);

            row += 2;
        }

        boolean empty = rows.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
    }

    private String sizeOf(Pet pet) {
        return sizeByBreed.getOrDefault(pet.breed().toLowerCase(), "-");
    }

    // ---------------------------------------------------
    // ANIMATIONS
    // ---------------------------------------------------

    private void playEntranceAnimation() {
        Node panel = petsOwnersGrid.getParent();
        if (panel instanceof VBox box) {
            List<Node> sections = new ArrayList<>(box.getChildren());
            Animations.playStaggeredEntrance(sections, 380, 90, 18);
        }
    }
}