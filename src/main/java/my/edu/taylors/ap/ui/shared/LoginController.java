package my.edu.taylors.ap.ui.shared;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.scenario.mine.MyAccountService;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.ArrayList;

public class LoginController {

    // login fields
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    // for animations
    @FXML private VBox loginForm;
    @FXML private VBox brandPanel;

    // label to show errors
    @FXML private Label errorLabel;

    // for login and registration logic
    private final MyAccountService accountService = new MyAccountService();

    // to switch between pages
    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    public void handleLogin(ActionEvent actionEvent) {
        try {
            Owner owner = accountService.login(
                    emailField.getText(),
                    passwordField.getText(), // password not hashed in this prototype
                    navigator.getSession().getOwners() // get the current list of owners from the user session
            );

            navigator.getSession().setCurrentOwner(owner);
            navigator.showMainLayout();
        } catch (Exception e) {
            // show the error in the label
            showError(e.getMessage());
        }
    }

    public void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    // go to the groomer entry page when the groomer button is clicked
    public void goToGroomerEntry(ActionEvent actionEvent) {
        navigator.showGroomerEntry();
    }

    // go to registration page when the register button is clicked
    public void goToRegister(ActionEvent actionEvent) {
        navigator.showRegister();
    }

    // ANIMATIONS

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
