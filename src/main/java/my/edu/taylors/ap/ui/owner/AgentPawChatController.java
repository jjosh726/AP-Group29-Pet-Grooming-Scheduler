package my.edu.taylors.ap.ui.owner;

import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.guardrail.OutputGuardrailException;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import my.edu.taylors.ap.AgentRuntime;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.ui.ConversationModel;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class AgentPawChatController implements Navigable {

    // header buttons
    @FXML private Button newChatButton; // TODO implement new chat section
    @FXML private Button agentTraceButton;
    @FXML private Button dataButton;

    // message input
    @FXML private TextField messageInput;

    // for UI changes and animations
    @FXML private VBox welcomeContainer;
    @FXML private VBox agentPawWelcomeContainer;
    @FXML private HBox actionCardContainer;
    @FXML private ScrollPane chatScrollPane;
    @FXML private VBox messagesContainer;

    // for agent trace and data tab
    @FXML private VBox inspectorPanel;
    @FXML private TabPane inspectorTabs;
    @FXML private ListView<String> traceListView;
    @FXML private ComboBox<Path> dataFileCombo;
    @FXML private TextArea dataTextArea;

    // FROM SKELETON UI
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "agent-worker");
        t.setDaemon(true);
        return t;
    });
    private Predicate<String> confirmer = summary -> false;   // replaced by the view
    private Runnable afterEachCall = () -> { };              // e.g. refresh the Data tab
    private Task<?> current;

    // IMPLEMENT NAVIGABLE
    private Navigator navigator;
    private AgentRuntime runtime;
    private ConversationModel model;

    // Store listeners as fields so WeakListChangeListener keeps them alive only while this view is active
    private ListChangeListener<ConversationModel.Entry> entriesListener;
    private ListChangeListener<String> traceListener;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;

        this.runtime = navigator.getSession().getRuntime();
        this.model = navigator.getSession().getModel();

        // 1. Replay previous messages from this session if any exist
        if (!model.entries().isEmpty()) {
            showChatView();
            for (ConversationModel.Entry entry : model.entries()) {
                addMessageBubble(entry);
            }
            Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
        }

        // 2. Listen for new messages (WeakListChangeListener prevents duplicate firing after reloading)
        entriesListener = change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    showChatView();
                    for (ConversationModel.Entry entry : change.getAddedSubList()) {
                        addMessageBubble(entry);
                    }
                    Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
                }
            }
        };
        model.entries().addListener(new javafx.collections.WeakListChangeListener<>(entriesListener));

        // AGENT TRACE TAB

        // add model trace lines into the list view
        traceListView.setItems(model.traceLines());

        // add listener to detect changes in trace lines
        model.traceLines().addListener((ListChangeListener<String>) c -> {
            // scroll to the newest
            traceListView.scrollTo(model.traceLines().size() - 1);
        });

        // DATA TAB

        // get all the file paths of the data files
        List<Path> files = runtime.module().dataFiles();

        // set the combobox items to an observable list of the data files
        dataFileCombo.setItems(FXCollections.observableArrayList(files));

        // setCellFactory controls how the items are arranged visually
        // takes a lambda expression because many cells need to be created
        dataFileCombo.setCellFactory(lv -> new FileNameCell());

        // controls how current selected item displayed inside main button area
        // only one cell so no need for lambda, just pass the instance
        dataFileCombo.setButtonCell(new FileNameCell());

        // set initial value to the first item in the combobox if files exist
        if (!files.isEmpty()) {
            dataFileCombo.setValue(files.get(0));
        }

        dataFileCombo.setOnAction(e -> refreshDataView());
        refreshDataView();

        // Auto-refresh Data tab after AI tool calls
        this.afterEachCall = this::refreshDataView;
    }

    private void addMessageBubble(ConversationModel.Entry entry) {
        if (entry.role() == ConversationModel.Role.USER) {
            // From the user

            Label prompt = new Label(entry.text());
            prompt.maxWidth(600);
            prompt.getStyleClass().add("chat-bubble-user");
            prompt.setWrapText(true);

            HBox promptContainer = new HBox(prompt);
            promptContainer.setAlignment(Pos.CENTER_RIGHT);

            messagesContainer.getChildren().add(promptContainer);
        } else if (entry.role() == ConversationModel.Role.AGENT) {
            // From the AI model

            // TextFlow allows for mixing bold, italic and regular text inline
            // while automatically wrapping lines
            TextFlow replyFlow = createFormattedTextFlow(entry.text());
            replyFlow.setMaxWidth(581);
            replyFlow.getStyleClass().add("chat-bubble-ai");

            HBox replyContainer = new HBox(replyFlow);
            replyContainer.setAlignment(Pos.CENTER_LEFT);

            messagesContainer.getChildren().add(replyContainer);
        } else if (entry.role() == ConversationModel.Role.SYSTEM || entry.role() == ConversationModel.Role.ERROR) {
            // From the AI model

            Label reply = new Label(entry.text());
            reply.maxWidth(581);
            reply.getStyleClass().add("chat-bubble-ai");
            if (entry.role() == ConversationModel.Role.ERROR) {
                reply.setStyle("-fx-background-color: #fdecea; -fx-text-fill: #8a1c12;");
            }
            reply.setWrapText(true);

            HBox promptContainer = new HBox(reply);
            promptContainer.setAlignment(Pos.CENTER_LEFT);

            messagesContainer.getChildren().add(promptContainer);
        }
    }

    private TextFlow createFormattedTextFlow(String rawText) {
        TextFlow flow = new TextFlow();
        if (rawText == null || rawText.isEmpty()) {
            return flow;
        }

        // Clean up markdown bullet points (- item or * item) into bullet characters
        String cleaned = rawText.replaceAll("(?m)^[*-]\\s+", "  •  ");

        // Match **bold** or *italic* segments
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("(\\*\\*.*?\\*\\*|\\*[^*\\n]+?\\*)");
        java.util.regex.Matcher matcher = pattern.matcher(cleaned);

        int lastEnd = 0;
        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                flow.getChildren().add(styledText(cleaned.substring(lastEnd, matcher.start()), false, false));
            }

            String token = matcher.group();
            if (token.startsWith("**") && token.endsWith("**")) {
                flow.getChildren().add(styledText(token.substring(2, token.length() - 2), true, false));
            } else if (token.startsWith("*") && token.endsWith("*")) {
                flow.getChildren().add(styledText(token.substring(1, token.length() - 1), false, true));
            }
            lastEnd = matcher.end();
        }

        if (lastEnd < cleaned.length()) {
            flow.getChildren().add(styledText(cleaned.substring(lastEnd), false, false));
        }

        return flow;
    }

    private Text styledText(String content, boolean bold, boolean italic) {
        Text t = new Text(content);
        t.getStyleClass().add("chat-bubble-text");
        if (bold) {
            t.setStyle("-fx-font-weight: bold;");
        } else if (italic) {
            t.setStyle("-fx-font-style: italic;");
        }
        return t;
    }

    private void showChatView() {
        welcomeContainer.setVisible(false);
        welcomeContainer.setManaged(false);
        chatScrollPane.setVisible(true);
        chatScrollPane.setManaged(true);
    }

    // HEADER METHODS (AGENT TRACE + DATA TAB)

    // class of a list cell, excepts it only shows the file name (ex. appointments.json) and not the full path
    private static class FileNameCell extends ListCell<Path> {
        @Override
        protected void updateItem(Path file, boolean empty) {
            super.updateItem(file, empty);

            // if empty file name or no file set text to null
            if (empty || file == null) {
                setText(null);
                return;
            }

            // otherwise just display the file name as is
            String fileName = file.getFileName().toString();
            setText(fileName);
        }
    }

    private void refreshDataView() {
        Path file = dataFileCombo.getValue();

        if (file == null) {
            dataTextArea.setText("");
            return;
        }

        try {
            dataTextArea.setText(
                    Files.exists(file) ? Files.readString(file) : "(file not created yet: " + file + ")"
            );
        } catch (IOException e) {
            dataTextArea.setText("Cannot read " + file + ": " + e.getMessage());
        }
    }

    private void toggleInspector(int tabIndex) {
        boolean isOpen = inspectorPanel.isVisible();

        // check whether current agent trace tab/data tab is equivalent to the given tabIndex
        boolean sameTab = inspectorTabs.getSelectionModel().getSelectedIndex() == tabIndex;

        // if its open and the same tab button in the header is clicked, close the inspector
        if (isOpen && sameTab) {
            handleCloseInspector();
            return;
        }

        inspectorTabs.getSelectionModel().select(tabIndex);
        inspectorPanel.setVisible(true);
        inspectorPanel.setManaged(true);

        if (tabIndex == 1) {
            refreshDataView();
        }
    }

    @FXML
    public void handleCloseInspector() {
        inspectorPanel.setVisible(false);
        inspectorPanel.setManaged(false);
    }

    @FXML
    public void handleRefreshData() {
        refreshDataView();
    }

    @FXML
    public void handleNewChat(ActionEvent event) {

    }

    @FXML
    public void handleAgentTrace(ActionEvent event) {
        toggleInspector(0);
    }

    @FXML
    public void handleDataSection(ActionEvent event) {
        toggleInspector(1);
    }

    // SUGGESTIONS AND ACTION CARDS
    @FXML
    public void handleSuggestionClick(ActionEvent event) {
        if (event.getSource() instanceof Button clickedButton) {
            messageInput.setText(clickedButton.getText());
        }
    }

    @FXML
    public void handleActionCardClick(ActionEvent event) {
        if (event.getSource() instanceof Button button && button.getUserData() instanceof String action) {
            switch (action) {
                case "bookAppointment":
                    messageInput.setText("I want to book an appointment for my pet [WRITE PET NAME OR BREED HERE] for the service [WRITE SERVICE NAME ex. full groom] starting at [START TIME] on [INSERT DATE HERE].");
                    break;
                case "registerPet":
                    messageInput.setText("I want to register my pet named [WRITE PET NAME HERE]. The pet breed is [WRITE PET BREED HERE].");
                    break;
                case "services":
                    messageInput.setText("Tell me about what services are provided.");
                    break;
                case "policies":
                    messageInput.setText("Tell me about the policies the groomers and store follow.");
                    break;
            }
        }
    }

    // MESSAGE SENDING
    @FXML
    public void handleSend(ActionEvent event) {
        onSend(messageInput.getText());
        messageInput.clear();
    }

    // ANIMATIONS
    @FXML
    public void initialize() {
        ArrayList<Node> sections = new ArrayList<>();

        for (Node child : agentPawWelcomeContainer.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        for (Node child : actionCardContainer.getChildren()) {
            if (child.isManaged()) {
                sections.add(child);
            }
        }

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }

    // ---------------------------------------------------------
    // FROM SKELETON CHATCONTROLLER
    // --------------------------------------------------------------
    /** The view supplies a dialog that asks the user "commit this?" and returns the answer. */
    public void setConfirmer(Predicate<String> confirmer) {
        this.confirmer = confirmer;
    }

    public void setAfterEachCall(Runnable r) {
        this.afterEachCall = r;
    }

    /** Send button / Enter key. */
    public void onSend(String text) {
        if (text == null || text.isBlank() || model.busyProperty().get()) {
            return;
        }
        String user = model.userIdProperty().get().trim();
        model.add(ConversationModel.Role.USER, text);
        run(() -> runtime.assistant().chat(user, text), reply -> model.add(ConversationModel.Role.AGENT, reply));
    }

    /**
     * Structured-output button: extract a POJO from the text, validate it with the house rules,
     * show it, and commit it only if the USER confirms.
     */
    public void onStructured(String text) {
        if (text == null || text.isBlank() || model.busyProperty().get()) {
            return;
        }
        String user = model.userIdProperty().get().trim();
        model.add(ConversationModel.Role.USER, "[" + runtime.module().structuredActionLabel() + "] " + text);
        run(() -> runtime.module().runStructured(user, text), result -> {
            model.add(ConversationModel.Role.SYSTEM, result.summary());
            if (result.committable()) {
                boolean yes = confirmer.test(result.summary());
                runtime.trace().log("structured.confirm", Map.of("user", user, "confirmed", yes));
                if (yes) {
                    run(result.commit(), done -> model.add(ConversationModel.Role.SYSTEM, done));
                } else {
                    model.add(ConversationModel.Role.SYSTEM, "Not committed.");
                }
            }
        });
    }

    /** Forget the current user's conversation (deletes runtime/memory/<user>.json). */
    public void onClearMemory() {
        String user = model.userIdProperty().get().trim();
        runtime.memoryStore().deleteMessages(user);
        runtime.trace().log("memory", Map.of("event", "cleared", "user", user));
        model.add(ConversationModel.Role.SYSTEM, "Memory cleared for " + user + ".");
    }

    /** Cancel button: stop waiting for a slow model. */
    public void onCancel() {
        if (current != null && current.isRunning()) {
            current.cancel(true);
        }
    }

    private <T> void run(Callable<T> work, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        current = task;
        model.busyProperty().set(true);
        task.setOnSucceeded(e -> {
            model.busyProperty().set(false);
            onSuccess.accept(task.getValue());
            afterEachCall.run();
        });
        task.setOnFailed(e -> {
            model.busyProperty().set(false);
            Throwable error = task.getException();
            runtime.trace().log("error", Map.of("where", "ui", "error", String.valueOf(error)));
            model.add(ConversationModel.Role.ERROR, explain(error));
            afterEachCall.run();
        });
        task.setOnCancelled(e -> {
            model.busyProperty().set(false);
            runtime.trace().log("cancelled", Map.of("by", "user"));
            model.add(ConversationModel.Role.SYSTEM, "Cancelled. (The model may still finish in the background; its answer is ignored.)");
        });
        worker.submit(task);
    }

    /** Turns exceptions into messages a user can act on. */
    static String explain(Throwable error) {
        if (error instanceof InputGuardrailException) {
            return "Blocked by input guardrail: " + error.getMessage();
        }

        if (error instanceof OutputGuardrailException) {
            return "The agent's answer failed a safety check and was withheld. Please rephrase your question.";
        }

        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof RuleViolationException rv) {
                String message = String.valueOf(rv.getMessage());

                if ("P4".equals(String.valueOf(rv.ruleId()))) {

                    if (message.contains("XL dogs can only start")) {
                        return "Sorry, XL dogs can only be scheduled at 9:00 AM. "
                                + "Your requested appointment has not been booked. "
                                + "Would you like to request a 9:00 AM appointment instead?";
                    }

                    if (message.contains("No groomer")) {
                        return "Sorry, no suitable groomer is available at your requested time. "
                                + "Your appointment has not been booked. "
                                + "Would you like to try another date?";
                    }
                }
                if ("P4".equals(String.valueOf(rv.ruleId()))) {
                    return "Sorry, XL dogs can only be scheduled at 9:00 AM. "
                            + "Your requested appointment has not been booked. "
                            + "Would you like to request a 9:00 AM appointment instead?";
                }
                return "House rule " + rv.ruleId() + ": " + rv.getMessage();
            }
            if (t instanceof ConnectException) {
                return "Cannot reach the model server. Is Ollama / LM Studio running? (" + t.getMessage() + ")";
            }
            if (t instanceof HttpTimeoutException) {
                return "The model took too long to answer. Try a smaller model or raise llm.timeoutSeconds.";
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return "Something went wrong: " + error.getClass().getSimpleName() + " - " + error.getMessage();
    }

    public void shutdown() {
        worker.shutdownNow();
    }
}
