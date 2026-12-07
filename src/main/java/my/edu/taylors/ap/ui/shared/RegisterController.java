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

public class RegisterController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label errorLabel;

    // for animations
    @FXML private VBox brandPanel;
    @FXML private VBox registerForm;

    private final MyAccountService accountService = new MyAccountService();

    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    public void handleRegister(ActionEvent actionEvent) {
        try {
            Owner owner = accountService.register(
                    nameField.getText(),
                    phoneField.getText(),
                    emailField.getText(),
                    passwordField.getText(),
                    confirmPasswordField.getText(),
                    navigator.getSession().getOwners()
            );

            navigator.getSession().getOwnerStore().append(owner);

            navigator.getSession().setCurrentOwner(owner);
            navigator.showMainLayout();
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    public void goToLogin(ActionEvent actionEvent) {
        navigator.showLogin();
    }

    public void goToGroomerEntry(ActionEvent actionEvent) {
        navigator.showGroomerEntry();
    }

    // ANIMATIONS

    @FXML
    private void initialize() {
        ArrayList<Node> sections = new ArrayList<>();

        for (Node child : brandPanel.getChildren()) {
            if (child.isManaged())  {
                sections.add(child);
            }
        }

        for (Node child : registerForm.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }

}
