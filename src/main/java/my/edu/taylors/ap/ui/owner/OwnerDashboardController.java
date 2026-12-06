package my.edu.taylors.ap.ui.owner;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.ui.*;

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
        loadServices(services);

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

        animations.playStaggeredEntrance(sections, 380, 90, 18);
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

    public void loadServices(List<GroomService> services) {
        servicesContainer.getChildren().clear();

        for (GroomService service : services) {
            // service code
            Label serviceCodeLabel = new Label(service.code());
            serviceCodeLabel.getStyleClass().add("service-code");

            // service name
            Label serviceNameLabel = new Label(service.name());
            serviceNameLabel.getStyleClass().add("service-name");

            // reusable grow regions
            Region vGrowRegion = new Region();
            VBox.setVgrow(vGrowRegion, Priority.ALWAYS);

            // service card
            VBox serviceCard = new VBox(
                    new VBox(serviceCodeLabel, serviceNameLabel),
                    vGrowRegion,
                    new VBox(4,
                            createDetailRow("Base Minutes", Integer.toString(service.baseMinutes())),
                            createDetailRow("Base Price", Money.rm(service.basePriceSen()))
                    )
            );
            serviceCard.setPrefWidth(230);
            serviceCard.setPrefHeight(155);
            HBox.setHgrow(serviceCard, Priority.ALWAYS);
            serviceCard.getStyleClass().add("service-card");

            servicesContainer.getChildren().add(serviceCard);
        }
    }

    private HBox createDetailRow(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("service-detail-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("service-detail-value");

        return new HBox(titleLabel, spacer, valueLabel);
    }

}
