package my.edu.taylors.ap.ui;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import my.edu.taylors.ap.ui.shared.LoginController;
import my.edu.taylors.ap.ui.shared.RegisterController;

import java.io.IOException;
import java.io.UncheckedIOException;

// connects the scene root, watermark and the user session data (agent runtime, owners and current owner)
public class Navigator {
    private static final String BASE = "/my/edu/taylors/ap/ui/";

    // create a new stack pane for the scene root, as we will add the watermark soon onto the stack pane
    private final StackPane sceneRoot = new StackPane();
    private final StackPane watermark;
    private final UserSession session;

    public Navigator(UserSession session) {
        this.session = session;

        // overlay method in watermark takes the group profile from agentRuntime
        this.watermark = Watermark.overlay(session.getRuntime().profile());
    }

    // GETTER METHODS - return root and user session (which contains agent runtime, owners and current owner basically shared data)
    public StackPane getRoot() {
        return sceneRoot;
    }

    public UserSession getSession() {
        return session;
    }

    // ---------------------------------------------
    // SHOW METHODS FOR ALL PAGES
    // Basically every single FXML page has their own show method in navigator to help switch scenes.
    // they use the display method also found in this class
    // ---------------------------------------------

    // DISPLAY METHOD
    // loads an FXML file and puts it in the window
    private FXMLLoader display (String fxmlPath) {
        try {
            // load the class resource aka the fxml file
            FXMLLoader loader = new FXMLLoader(getClass().getResource(BASE + fxmlPath));

            // load method parses the fxml file and builds live JavaFX ui object tree in memory
            // to display on screen
            // must be caught by an IOException (checked)
            Parent screen = loader.load();

            sceneRoot.getStylesheets().setAll(screen.getStylesheets());
            sceneRoot.getChildren().setAll(screen, watermark);
            return loader;
        } catch (IOException e) {
            // illegalStateException is a runtime error
            // when a method is called before object is properly setup
            throw new IllegalStateException("could not load " + fxmlPath, e);
        }
    }

    public void showLogin() {
        FXMLLoader loader = display("shared/Login.fxml");
        LoginController controller = loader.getController();
        controller.setNavigator(this);
    }

    public void showRegister() {
        FXMLLoader loader = display("shared/Register.fxml");
        RegisterController controller = loader.getController();
        controller.setNavigator(this);
    }

    public void showGroomerEntry() {
        display("shared/GroomerEntry.fxml");
        // TODO add GroomerEntryController.setNavigator(this) when that controller exists
    }

    public void showMainLayout() {
        FXMLLoader loader = display("MainLayout.fxml");
        MainLayoutController main = loader.getController();

        // sets the navigator (to be passed into controllers for the centre areas)
        main.setNavigator(this);

        // set the role to the owner
        main.setRole(MainLayoutController.Role.OWNER);

        // set user info shown in bottom right of screen
        main.setUserInfo(session.getCurrentOwner().name(), "Pet Owner");
        main.loadView("owner/OwnerDashboard.fxml");

        // change the logout runnable to logout from session (sets the currentOwner to null and shows login)
        main.setOnLogout(() -> {
            session.logout();
            showLogin();
        });
    }
}
