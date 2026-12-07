package my.edu.taylors.ap.ui.owner;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;
import my.edu.taylors.ap.ui.util.ServiceCardGenerator;

import java.util.ArrayList;
import java.util.List;

public class PricesServicesController implements Navigable {

    @FXML private HBox servicesContainer;

    @FXML private VBox breedSizesContainer;
    @FXML private GridPane durationGrid;
    @FXML public VBox pricingFaqContainer;
    @FXML public VBox ownerGuideContainer;

    public void setNavigator(Navigator navigator) {
        // LOAD SERVICES
        List<GroomService> services = navigator.getSession().getServices();
        ServiceCardGenerator.loadServices(servicesContainer, services);

        // animations
        List<Node> sections = new ArrayList<>();

        for (Node child : servicesContainer.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        sections.add(breedSizesContainer);
        sections.add(durationGrid);

        for (Node child : pricingFaqContainer.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        for (Node child : ownerGuideContainer.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }
}
