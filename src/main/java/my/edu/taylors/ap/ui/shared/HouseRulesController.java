package my.edu.taylors.ap.ui.shared;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.ArrayList;
import java.util.List;

public class HouseRulesController {

    public GridPane policyGrid;
    public HBox heroBanner;

    @FXML
    private void initialize() {
        List<Node> sections = new ArrayList<>();

        sections.add(heroBanner);

        for (Node child : policyGrid.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }
}
