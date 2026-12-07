package my.edu.taylors.ap.ui.owner;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.ui.*;
import my.edu.taylors.ap.ui.util.ServiceCardGenerator;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.ArrayList;
import java.util.List;

public class OwnerDashboardController implements Navigable, ChildNavigable {

    @FXML private HBox servicesContainer;
    @FXML private HBox statCardsRow;
    @FXML private VBox locationCard;
    @FXML private VBox hoursCard;
    @FXML private VBox policyCard;

    @FXML private Label petCountLabel;
    @FXML private Label appointmentCountLabel;

    private MainLayoutController mainLayout;

    public void setNavigator(Navigator navigator) {

        // LOAD SERVICES
        List<GroomService> services = navigator.getSession().getServices();
        ServiceCardGenerator.loadServices(servicesContainer, services);

        // LOAD PET COUNT
        try {
            int myPetCount = navigator.getSession().getMyPets().size();
            int myAppointmentCount = navigator.getSession().getMyAppointments().size();

            petCountLabel.setText(Integer.toString(myPetCount));
            appointmentCountLabel.setText(Integer.toString(myAppointmentCount));
        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }

        // PLAY ANIMATIONS
        ArrayList<Node> sections = new ArrayList<>();

        for (Node child : statCardsRow.getChildren()) if (child.isManaged()) sections.add(child);
        for (Node child : servicesContainer.getChildren()) if (child.isManaged()) sections.add(child);
        sections.add(locationCard);
        sections.add(hoursCard);
        sections.add(policyCard);

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }

    public void setMainLayout(MainLayoutController mainLayout) {
        this.mainLayout = mainLayout;
    }

    @FXML
    public void handleViewPets(ActionEvent event) {
        mainLayout.navigateTo("owner/MyPets.fxml");
    }

    @FXML
    public void handleViewAppointments(ActionEvent event) {
        mainLayout.navigateTo("owner/Appointments.fxml");
    }

}
