package my.edu.taylors.ap.ui.owner;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import my.edu.taylors.ap.scenario.mine.MyAccountService;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;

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

    private Owner owner;
    private Navigator navigator;

    private final MyAccountService accountService = new MyAccountService();

    @Override
    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
        owner = navigator.getSession().getCurrentOwner();

        setUserInformation();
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
        editDrawerOverlay.setVisible(true);
        editDrawerOverlay.setManaged(true);

        editNameField.setText(owner.name());
        editEmailField.setText(owner.email());
        editPhoneField.setText(owner.phoneNo());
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
