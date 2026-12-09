package my.edu.taylors.ap.ui.owner;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.Breed;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.*;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;
import my.edu.taylors.ap.ui.util.PetCardArt;

import java.util.ArrayList;
import java.util.List;

public class MyPetsController implements Navigable {

    @FXML private FlowPane petsGrid;

    @FXML private StackPane registerDrawerOverlay;
    @FXML private TextField petNameField;
    @FXML private TextField petBreedField;
    @FXML private Label errorLabel;

    private List<Breed> breeds;

    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        try {
            this.navigator = navigator;

            List<Pet> myPets = navigator.getSession().getMyPets();
            breeds = navigator.getSession().getBreeds();

            loadPets(myPets, breeds);

            // handle animations
            List<Node> sections = new ArrayList<>();

            for (Node child : petsGrid.getChildren()) if (child.isManaged()) sections.add(child);

            animatePetCards(sections);

        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }
    }

    @FXML
    public void handleOpenRegisterDrawer() {
        registerDrawerOverlay.setVisible(true);
        registerDrawerOverlay.setManaged(true);
    }

    @FXML
    public void handleCloseRegisterDrawer() {
        registerDrawerOverlay.setVisible(false);
        registerDrawerOverlay.setManaged(false);
    }

    @FXML
    public void handleRegisterPet() {
        try {
            JsonStore<Pet> petStore = navigator.getSession().getPetStore();

            String petName = petNameField.getText();
            String petBreed = petBreedField.getText();

            if (petName == null || petName.trim().isEmpty()
                    || petBreed == null || petBreed.trim().isEmpty())
                throw new InvalidPetDetailsException("Pet name or breed cannot be empty.");

            // check if owner already has a pet of the same name
            for (Pet existing : navigator.getSession().getMyPets()) {
                if (existing.name().equalsIgnoreCase(petName.trim())) {
                    throw new InvalidPetDetailsException("You already have a pet named '" + petName.trim() + "'.");
                }
            }

            // check if the given pet breed is valid
            sizeOf(petBreed);

            String newPetId = String.format(
                    "PET-%03d",
                    petStore.findAll().size() + 1
            );

            /* Creates a new pet record. */
            Pet newPet = new Pet(
                    newPetId,
                    petName.trim(),
                    petBreed.trim(),
                    navigator.getSession().getCurrentOwner().ownerId(),
                    0
            );

            petStore.append(newPet);

            loadPets(navigator.getSession().getMyPets(), breeds);

            handleCloseRegisterDrawer();

            // animate new pet card
            List<Node> sections = new ArrayList<>();
            sections.add(petsGrid.getChildren().getLast());
            animatePetCards(sections);

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    public String sizeOf(String breed) throws BreedNotFoundException {
        if (breed == null) throw new BreedNotFoundException(breed);

        String wantedBreed = breed.trim();
        for (Breed b : breeds) {
            if (b.breed().equalsIgnoreCase(wantedBreed)) return b.size();
        }

        // if no breeds found, throw breed not found exception
        throw new BreedNotFoundException(breed);
    }

    public void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }


    private void loadPets(List<Pet> pets, List<Breed> breeds) {
        petsGrid.getChildren().clear();

        for (Pet pet : pets) {
            Label petNameLabel = new Label(pet.name());
            petNameLabel.getStyleClass().add("pet-name");

            Label petBreedLabel = new Label(pet.breed());
            petNameLabel.getStyleClass().add("pet-breed");

            for (Breed breed : breeds) {
                if (breed.breed().equalsIgnoreCase(pet.breed())) {
                    petBreedLabel.setText(petBreedLabel.getText() + " (" + breed.size() + ")");
                }
            }

            VBox petCard = new VBox(
                    new VBox(6, petNameLabel, petBreedLabel),
                    new VBox(10,
                            loadPetDetail("PET ID", pet.petId()),
                            loadPetDetail("Owner ID", pet.ownerId()),
                            loadPetDetail("Visits", Integer.toString(pet.visits()))
                    )
            );
            petCard.getStyleClass().add("pet-card");
            petCard.setPrefWidth(300);
            petCard.setPrefHeight(200);

            PetCardArt.attach(petCard, pet.breed(), pet.petId());

            petsGrid.getChildren().add(petCard);
        }
    }

    private HBox loadPetDetail(String text, String value) {
        Label detailLabel = new Label(text);
        detailLabel.getStyleClass().add("pet-detail-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("pet-detail-value");

        return new HBox(
                detailLabel,
                spacer,
                valueLabel
        );
    }

    private void animatePetCards(List<Node> sections) {
        Animations.playStaggeredEntrance(sections, 390, 90, 18);
    }
}
