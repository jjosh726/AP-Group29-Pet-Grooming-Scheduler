package my.edu.taylors.ap.ui.groomer;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.scenario.mine.Groomer;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.ArrayList;

public class GroomerEntryController implements Navigable {

    // this is just a prototype where all groomers share the same password
    private static final String GROOMER_PASSWORD = "12345678";

    @FXML public VBox brandPanel;
    @FXML public VBox loginForm;

    @FXML private TextField nameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    public void handleEnterOwnerView() {
        navigator.showLogin();
    }

    @FXML
    public void handleLogin() {
        String name;
        String password;

        if (nameField.getText() == null) name = "";
        else name = nameField.getText().trim();

        if (passwordField.getText() == null) password = "";
        else password = passwordField.getText().trim();

        if (name.isEmpty() || password.isEmpty()) {
            showError("Please enter your name and password.");
            return;
        }

        Groomer matchingGroomer = null;
        for (Groomer g : navigator.getSession().getGroomers()) {
            if (g.name().equalsIgnoreCase(name)) {
                matchingGroomer = g;
                break;
            }
        }

        if (matchingGroomer == null || !GROOMER_PASSWORD.equals(password)) {
            showError("Incorrect name or password.");
            return;
        }

        errorLabel.setVisible(false);
        errorLabel.setVisible(false);

        navigator.getSession().setCurrentGroomer(matchingGroomer);
        navigator.showMainLayout();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    @FXML
    private void initialize() {
        // Collect all visible sections inside loginForm + the bottom groomer link
        ArrayList<Node> sections = new ArrayList<>();

        for (Node child : brandPanel.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        for (Node child : loginForm.getChildren()) {
            if (child.isManaged()) { // Skips hidden errorLabel
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }
}
