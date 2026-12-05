package my.edu.taylors.ap;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import my.edu.taylors.ap.config.AppConfig;
import my.edu.taylors.ap.data.JsonStore;
import my.edu.taylors.ap.scenario.mine.MyScenarioModule;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.ui.*;
import my.edu.taylors.ap.ui.shared.LoginController;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;


/** JavaFX entry point:  mvn javafx:run */
public class App extends Application {

    private AgentRuntime runtime;
    private ChatController controller;

    @Override
    public void start(Stage stage) {

        // LOAD KODCHASAN FONTS
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Kodchasan/Kodchasan-Regular.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Kodchasan/Kodchasan-Medium.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Kodchasan/Kodchasan-SemiBold.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Kodchasan/Kodchasan-Bold.ttf"), 14);

        // LOAD INTER FONTS
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Inter/static/Inter_18pt-Regular.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Inter/static/Inter_18pt-Medium.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Inter/static/Inter_18pt-SemiBold.ttf"), 14);
        Font.loadFont(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/fonts/Inter/static/Inter_18pt-Bold.ttf"), 14);

        try {
            AppConfig config = AppConfig.load();
            runtime = AgentRuntime.start(config, config.clock());

            // -----------------------------------------------------------------------------------------
            // UPDATED UI CONFIGURATION STARTS HERE
            // -----------------------------------------------------------------------------------------

            // GET OWNERS.JSON JSONSTORE FILE, AND PASS INTO USERSESSION
            Path scenarioDir = config.scenariosDir().resolve(runtime.profile().scenario().folder());
            Path dataDir = scenarioDir.resolve("data");
            Path runtimeDir = config.runtimeDir();

            // CREATE THE CONVERSATION MODEL
            ConversationModel model = new ConversationModel();
            model.userIdProperty().set(runtime.module().defaultUserId());

            // UserSession holds all the shared data for the UI, such as the agentRuntime, the list of owners, appointments, pets and currentOwner
            // it works similar to the original ChatView
            // to get all the JsonStore (owner, appointments, pets)
            // need to get it from runtime by casting it to MyScenarioModules
            // this is so that the stores can be used OUTSIDE of the chat model

            MyScenarioModule module = (MyScenarioModule) runtime.module();
            UserSession session = new UserSession(model, runtime, module);
            Navigator navigator = new Navigator(session);

            navigator.showLogin();

            stage.setTitle("AP ASSIGNMENT - " + runtime.profile().scenario().title() + " - " + runtime.profile().groupCode());
            // stage.setScene(new Scene(view.build(), 1366, 768));

            stage.setScene(new Scene(navigator.getRoot(), 1200, 800));
            stage.setMaximized(true);
            stage.show();

            // -----------------------------------------------------------------------------------------
            // UPDATED UI CONFIGURATION ENDS HERE
            // -----------------------------------------------------------------------------------------

        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("The agent could not start");
            a.showAndWait();
            Platform.exit();
            return;
        }

        /* SKELETON UI
        ConversationModel model = new ConversationModel();
        model.userIdProperty().set(runtime.module().defaultUserId());
        controller = new ChatController(model, runtime);
        ChatView view = new ChatView(model, controller, runtime.profile(),
                runtime.module().structuredActionLabel(), runtime.module().dataFiles());
        model.add(ConversationModel.Role.SYSTEM, "Connected to " + runtime.config().provider() + " / "
                + runtime.config().modelName() + ". Trace file: " + runtime.trace().currentFile());

        stage.setTitle("AP ASSIGNMENT - " + runtime.profile().scenario().title() + " - " + runtime.profile().groupCode());
        stage.setScene(new Scene(view.build(), 1366, 768));
        stage.setMaximized(true);
        stage.show();
         */
    }

    @Override
    public void stop() throws Exception {
        if (controller != null) {
            controller.shutdown();
        }
        if (runtime != null) {
            runtime.close();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
