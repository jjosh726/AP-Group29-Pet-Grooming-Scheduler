package my.edu.taylors.ap.ui.owner;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import my.edu.taylors.ap.scenario.mine.MyAccountService;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.util.ArrayList;
import java.util.List;

public class AccountSettingsController implements Navigable {

    @FXML private Label ownerIdBadgeLabel;
    @FXML private Label profileHeaderNameLabel;

    @FXML private Label fullNameValueLabel;
    @FXML private Label emailValueLabel;
    @FXML private Label phoneValueLabel;

    @FXML private StackPane editDrawerOverlay;
    @FXML private TextField editNameField;
    @FXML private TextField editEmailField;
    @FXML private TextField editPhoneField;
    @FXML private Label errorLabel;

    @FXML private VBox editDrawerCard;
    @FXML private Label editAvatarInitialLabel;
    @FXML private Label editNameHeaderLabel;
    @FXML private Label editOwnerIdLabel;
    @FXML private VBox contentBox;

    private Owner owner;
    private Navigator navigator;

    private final MyAccountService accountService = new MyAccountService();

    @Override
    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
        owner = navigator.getSession().getCurrentOwner();

        setUserInformation();

        Animations.playStaggeredEntrance(new ArrayList<>(contentBox.getChildren()), 360, 80, 18);
    }

    public void setUserInformation() {
        ownerIdBadgeLabel.setText("Owner ID: " + owner.ownerId());
        profileHeaderNameLabel.setText(owner.name());

        fullNameValueLabel.setText(owner.name());
        emailValueLabel.setText(owner.email());
        phoneValueLabel.setText(owner.phoneNo());
    }

    @FXML
    public void handleOpenEditDrawer() {
        editNameField.setText(owner.name());
        editEmailField.setText(owner.email());
        editPhoneField.setText(owner.phoneNo());

        String name = owner.name() == null ? "" : owner.name().trim();
        editAvatarInitialLabel.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        editNameHeaderLabel.setText(name);
        editOwnerIdLabel.setText("Owner ID: " + owner.ownerId());

        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        editDrawerOverlay.setVisible(true);
        editDrawerOverlay.setManaged(true);

        // slide in from the right
        editDrawerCard.setTranslateX(60);
        editDrawerCard.setOpacity(0);

        // animations
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), editDrawerCard);
        slide.setToX(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), editDrawerCard);
        fade.setToValue(1);
        new ParallelTransition(slide, fade).play();
    }

    @FXML
    public void handleLogout() {
        navigator.getSession().logout();
        navigator.showLogin();
    }

    @FXML
    public void handleSaveProfile() {
        try {
            List<Owner> owners = new ArrayList<>(navigator.getSession().getOwners());

            Owner updated = accountService.editUserAccount(
                    owner,
                    editNameField.getText(),
                    editPhoneField.getText(),
                    editEmailField.getText(),
                    owners
            );

            // swap  old owner for  updated one, write list back to owners.json
            owners.replaceAll(o -> o.ownerId().equalsIgnoreCase(updated.ownerId()) ? updated : o);
            navigator.getSession().getOwnerStore().saveAll(owners);   // see note below

            navigator.getSession().setCurrentOwner(updated);
            owner = updated;
            setUserInformation();

            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            handleCloseEditDrawer();
        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    @FXML
    public void handleCloseEditDrawer() {
        editDrawerOverlay.setVisible(false);
        editDrawerOverlay.setManaged(false);
    }

}
