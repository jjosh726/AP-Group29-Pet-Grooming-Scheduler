package my.edu.taylors.ap.ui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.AgentRuntime;
import my.edu.taylors.ap.ui.util.Animations;
import my.edu.taylors.ap.ui.util.BackgroundBlobs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ArrayList;

/*
* Controller for MainLayout.fxml
* Holds the sidebar and the centre area.
* Other screens such as the main dashboard the ai chat sessions etc are loaded into the centre area.
* */
public class MainLayoutController implements Navigable {

    // there are two roles within the application
    // role decides the sidebar colour and menu items
    public enum Role {
        OWNER,
        GROOMER
    }

    // folder that holds all the fxml files on the classpath
    private static final String UI_BASE = "/my/edu/taylors/ap/ui";

    private static final String OWNER_SIDEBAR = "owner-sidebar";
    private static final String CUSTOMER_SIDEBAR = "customer-sidebar"; // same as owner sidebar
    private static final String GROOMER_SIDEBAR = "groomer-sidebar";
    private static final String OWNER_THEME = "owner-theme";
    private static final String GROOMER_THEME = "groomer-theme";
    private static final String NAV_ACTIVE = "nav-button-active";

    private AgentRuntime runtime;

    @FXML private BorderPane rootPane;
    @FXML private VBox sidebar;
    @FXML private StackPane contentArea;

    @FXML private VBox ownerNav;
    @FXML private VBox groomerNav;
    @FXML private VBox accountBox;

    @FXML private Button settingsButton;
    @FXML private Label profileNameLabel;
    @FXML private Label profileRoleLabel;

    private Role currentRole = Role.OWNER;
    private Runnable onLogout = () -> { };
    private final BackgroundBlobs blobs = new BackgroundBlobs();

    // to pass into the views in the centre areas
    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    // Runs after FXML is loaded
    @FXML
    private void initialize() {
        setRole(currentRole);
        blobs.attachTo(rootPane);
    }

    public void playSidebarEntrance() {
        ArrayList<Node> sections = new ArrayList<>();

        // Only animate the currently active role's navigation container
        VBox activeNav = (currentRole == Role.OWNER) ? ownerNav : groomerNav;
        for (Node child : activeNav.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        for (Node child : accountBox.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }

    public void initRuntime(AgentRuntime runtime) {
        this.runtime = runtime;

        setRole(Role.OWNER);

        setUserInfo(runtime.module().defaultUserId(), "Pet Owner");
    }

    // ----------------------------------------------------
    // Loading Screen into the centre area
    // ----------------------------------------------------

    /*
    * replaces the centre area with the specific fxml file so the sidebar doesnt have to be rerendered
    *
    * fxmlPath
    * path inside the ui folder, for example 'owner/MyPets.fxml'
    * a path starts with '/' is used as a full classpath as well
    *
    * */

    public void loadView(String fxmlPath) {
        String fullPath = fxmlPath.startsWith("/") ? fxmlPath : UI_BASE + "/" +  fxmlPath;

        URL location = getClass().getResource(fullPath);

        if (location == null) {
            throw new IllegalArgumentException("FXML file not found " + fullPath);
        }

        try {
            FXMLLoader loader = new FXMLLoader(location);
            Node view = loader.load();

            // pass the navigator into the controllers of the view so that
            // the child controllers can use getSession and get JsonStore
            if (loader.getController() instanceof Navigable child && navigator != null) {
                child.setNavigator(navigator);
            }

            if (loader.getController() instanceof ChildNavigable child) {
                child.setMainLayout(this);
            }

            contentArea.getChildren().setAll(view);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + fullPath, e);
        }
    }

    // ------------------------------------------------------------
    // switching between owner and groomer
    // ------------------------------------------------------------

    // set sidebar colours and menu for given role
    public void setRole(Role role) {
        currentRole = role;

        boolean owner = (role == role.OWNER);

        // only add the owner / groomer sidebar
        sidebar.getStyleClass().removeAll(OWNER_SIDEBAR, CUSTOMER_SIDEBAR, GROOMER_SIDEBAR);
        sidebar.getStyleClass().add(owner ? OWNER_SIDEBAR : GROOMER_SIDEBAR);

        // only add groomer related themes in the sidebar
        rootPane.getStyleClass().removeAll(OWNER_THEME, GROOMER_THEME);
        rootPane.getStyleClass().add(owner ? OWNER_THEME : GROOMER_THEME);

        // recolour the animated background blobs to match
        blobs.setGroomerTheme(!owner);

        // set visible and set managed for the navigation bar for either only the groomer or only the owner
        showOnly(ownerNav, owner);
        showOnly(groomerNav, !owner);

        // only owner has settings button
        showOnly(settingsButton, owner);
    }

    private void showOnly(Node node, boolean show) {
        node.setVisible(show);

        // parent layout container should include the node in size and position calculations
        node.setManaged(show);
    }

    public void toggleSidebarTheme() {
        setRole(currentRole == Role.OWNER ? Role.GROOMER : Role.OWNER);
    }

    public Role getCurrentRole() {
        return currentRole;
    }

    // set name and role text at the bottom of the sidebar in the profile area
    public void setUserInfo(String name, String roleText) {
        profileNameLabel.setText(name);
        profileRoleLabel.setText(roleText); // roletext is like pet owner or groomer
    }

    // set what happen on logout
    public void setOnLogout(Runnable onLogout) {
        this.onLogout = (onLogout != null) ? onLogout : () -> { };
    }

    // --------------------------------------------------------------
    // button handlers
    // ---------------------------------------------------------------

    // used by every menu button,
    // screen open is stored in button user data
    @FXML
    private void handleNavigation(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        Object target = clicked.getUserData();

        if (!(target instanceof String fxmlPath)) return;

        setActiveButton(clicked);

        Animations.clickBounce(clicked);
        Animations.iconWiggle(clicked.getGraphic());

        loadView(fxmlPath);
    }

    @FXML
    private void handleLogout() {
        onLogout.run();
    }

    private void setActiveButton(Button active) {
        clearActive(ownerNav);
        clearActive(groomerNav);
        clearActive(accountBox);

        if (!active.getStyleClass().contains(NAV_ACTIVE)) {
            active.getStyleClass().add(NAV_ACTIVE);
        }
    }

    private void clearActive(Pane container) {
        for (Node child : container.getChildren()) {
            if (child instanceof Button button) {
                button.getStyleClass().remove(NAV_ACTIVE);
            } else if (child instanceof Pane nested) {
                clearActive(nested);
            }
        }
    }

    public void navigateTo(String fxmlPath) {
        loadView(fxmlPath);
        highlightButtonByPath(ownerNav, fxmlPath);
        highlightButtonByPath(groomerNav, fxmlPath);
    }

    private void highlightButtonByPath(Pane container, String fxmlPath) {
        for (Node child : container.getChildren()) {
            if (child instanceof Button btn && fxmlPath.equals(btn.getUserData())) {
                setActiveButton(btn);
                return;
            } else if (child instanceof Pane nested) {
                highlightButtonByPath(nested, fxmlPath);
            }
        }
    }

}
