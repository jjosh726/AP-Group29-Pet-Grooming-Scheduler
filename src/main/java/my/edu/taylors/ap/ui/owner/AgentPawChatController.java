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
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import my.edu.taylors.ap.AgentRuntime;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.common.StructuredResult;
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

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.scene.Group;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Shape;
import javafx.util.Duration;
import my.edu.taylors.ap.ui.util.ThinkingScenes;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class AgentPawChatController implements Navigable {

    // message input
    @FXML private TextArea messageInput;
    @FXML private Button sendButton;
    @FXML private Button cancelButton;

    @FXML private Button structuredButton;
    @FXML private Label statusLabel;
    @FXML private VBox inputBar;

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

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mma", Locale.ENGLISH);

    // whether the structured result is waiting for confirmation
    private boolean awaitingConfirmation = false;

    @FXML
    public void handleStructured() {
        if (model.busyProperty().get()) return;
        String text = messageInput.getText();
        if (text == null || text.isBlank()) return;

        // calls runtime.module().runStructured(...)
        onStructured(text.strip());
        messageInput.clear();
    }

    // locks or unlocks everything the user could type or click at the bottom
    private void setAwaitingConfirmation(boolean waiting) {
        awaitingConfirmation = waiting;
        inputBar.setDisable(waiting);
        statusLabel.setText(waiting ? "Confirm or cancel the booking above to keep chatting." : "");
    }

    private record Phase(int fromSecond, String text, int scene) { }
    private static final List<Phase> PHASES = List.of(
            new Phase(0,  "Pawing for an answer...", 0),
            new Phase(5,  "Sniffing out the details...", 1),
            new Phase(12, "Chasing a tangled thought...", 2),
            new Phase(20, "Digging up a bone of an answer...", 3),
            new Phase(30, "Zoomies while we wait!", 4),
            new Phase(45, "Taking a quick catnap...", 5),
            new Phase(65, "Still on it! Big thoughts take time...", 6)
    );

    private LocalTime lastUserTime;        // time of the latest USER bubble (for fallback elapsed time)
    private Long waitStartNanos;           // set in run(); null if this view was opened mid-wait
    private Long pendingElapsedMs;         // exact response time handed from run() to the AGENT bubble

    private ChangeListener<Boolean> busyListener;
    private HBox thinkingRow;
    private Label thinkingTitle;
    private Label thinkingTimer;
    private Pane thinkingStage;
    private Runnable stopScene;
    private int currentScene = -1;
    private long thinkingStartNanos;
    private Timeline thinkingTimeline;
    private Animation thinkingBob;

    // FROM SKELETON UI
    private final ExecutorService worker = Executors.newCachedThreadPool(r -> {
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
                addMessageBubble(entry, false);
            }
            Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
        }

        // 2. Listen for new messages (WeakListChangeListener prevents duplicate firing after reloading)
        entriesListener = change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    showChatView();
                    for (ConversationModel.Entry entry : change.getAddedSubList()) {
                        addMessageBubble(entry, false);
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

        // at the end of setNavigator (after afterEachCall is set)
        sendButton.disableProperty().bind(model.busyProperty());

        // structured result button text comes from MyScenarioModule
        structuredButton.setText(runtime.module().structuredActionLabel());
        structuredButton.disableProperty().bind(model.busyProperty());


        busyListener = (obs, wasBusy, isBusy) -> {
            showCancelButton(isBusy);
            if (isBusy) showThinking(); else hideThinking();
        };
        model.busyProperty().addListener(new WeakChangeListener<>(busyListener));
        if (model.busyProperty().get()) {
            showCancelButton(true);
            // reopened the view mid-wait
            showThinking();
        }
    }

    private void addMessageBubble(ConversationModel.Entry entry, boolean animate) {
        Node row = null;

        if (entry.role() == ConversationModel.Role.USER) {
            lastUserTime = entry.time();

            Label prompt = new Label(entry.text());
            prompt.setMaxWidth(600);
            prompt.setWrapText(true);
            prompt.getStyleClass().add("chat-bubble-user");

            Label meta = new Label("Sent " + TIME_FORMAT.format(entry.time()));
            meta.getStyleClass().add("chat-meta");

            VBox box = new VBox(4, prompt, meta);
            box.setAlignment(Pos.CENTER_RIGHT);
            HBox container = new HBox(box);
            container.setAlignment(Pos.CENTER_RIGHT);
            row = container;

        } else if (entry.role() == ConversationModel.Role.AGENT) {
            TextFlow replyFlow = createFormattedTextFlow(entry.text());
            replyFlow.setMaxWidth(581);
            replyFlow.getStyleClass().add("chat-bubble-ai");

            String metaText = "Replied " + TIME_FORMAT.format(entry.time());
            Long ms = resolveElapsedMs(entry);
            if (ms != null) metaText += " · took " + formatElapsed(ms);
            Label meta = new Label(metaText);
            meta.getStyleClass().add("chat-meta");

            VBox box = new VBox(4, replyFlow, meta);
            box.setAlignment(Pos.CENTER_LEFT);
            HBox container = new HBox(box);
            container.setAlignment(Pos.CENTER_LEFT);
            row = container;

        } else if (entry.role() == ConversationModel.Role.SYSTEM || entry.role() == ConversationModel.Role.ERROR) {
            Label reply = new Label(entry.text());
            reply.setMaxWidth(581);
            reply.setWrapText(true);
            reply.getStyleClass().add("chat-bubble-ai");
            if (entry.role() == ConversationModel.Role.ERROR) {
                reply.setStyle("-fx-background-color: #fdecea; -fx-text-fill: #8a1c12;");
            }
            HBox container = new HBox(reply);
            container.setAlignment(Pos.CENTER_LEFT);
            row = container;
        }

        if (row != null) appendRow(row, animate);
    }

    // keeps the thinking bubble as the last row if a message arrives mid-wait
    private void appendRow(Node row, boolean animate) {
        int idx = thinkingRow != null ? messagesContainer.getChildren().indexOf(thinkingRow) : -1;
        if (idx >= 0) messagesContainer.getChildren().add(idx, row);
        else messagesContainer.getChildren().add(row);

        if (animate) Animations.playStaggeredEntrance(List.of(row), 260, 0, 12);
    }

    // exact time from run() for live replies, entry-time difference (1s precision) when replaying
    private Long resolveElapsedMs(ConversationModel.Entry entry) {
        if (pendingElapsedMs != null) {
            long ms = pendingElapsedMs;
            pendingElapsedMs = null;
            return ms;
        }
        if (lastUserTime == null) return null;
        long ms = java.time.Duration.between(lastUserTime, entry.time()).toMillis();
        return ms < 0 ? ms + 24L * 3_600_000L : ms;
    }

    private static String formatElapsed(long ms) {
        if (ms < 10_000) return String.format(Locale.ENGLISH, "%.1fs", ms / 1000.0);
        long s = Math.round(ms / 1000.0);
        return s < 60 ? s + "s" : (s / 60) + "m " + String.format("%02ds", s % 60);
    }

    private static String formatClock(long seconds) {
        return seconds < 60 ? seconds + "s" : (seconds / 60) + "m " + String.format("%02ds", seconds % 60);
    }

    private void showThinking() {
        if (thinkingRow != null) return;

        var logoUrl = getClass().getResource("/my/edu/taylors/ap/ui/assets/logo/chat/agent_paw_logo.png");
        ImageView logo = new ImageView(logoUrl != null ? new Image(logoUrl.toExternalForm()) : null);
        logo.setFitWidth(34);
        logo.setPreserveRatio(true);

        thinkingTitle = new Label(PHASES.get(0).text());
        thinkingTitle.getStyleClass().add("thinking-title");

        thinkingStage = new Pane();
        thinkingStage.setPrefSize(ThinkingScenes.W, ThinkingScenes.H);
        thinkingStage.setMinSize(ThinkingScenes.W, ThinkingScenes.H);
        thinkingStage.setMaxSize(ThinkingScenes.W, ThinkingScenes.H);
        thinkingStage.setClip(new Rectangle(ThinkingScenes.W, ThinkingScenes.H));

        thinkingTimer = new Label();
        thinkingTimer.getStyleClass().add("chat-meta");

        HBox bubble = new HBox(12, logo, new VBox(4, thinkingTitle, thinkingStage, thinkingTimer));
        bubble.setAlignment(Pos.CENTER_LEFT);
        bubble.getStyleClass().add("thinking-bubble");

        thinkingRow = new HBox(bubble);
        thinkingRow.setAlignment(Pos.CENTER_LEFT);

        // start counting from when the request was sent (or from the last user message if reopened mid-wait)
        if (waitStartNanos != null) {
            thinkingStartNanos = waitStartNanos;
        } else if (lastUserTime != null) {
            long ms = Math.max(0, java.time.Duration.between(lastUserTime, LocalTime.now()).toMillis());
            thinkingStartNanos = System.nanoTime() - ms * 1_000_000L;
        } else {
            thinkingStartNanos = System.nanoTime();
        }

        appendRow(thinkingRow, true);
        tickThinking();

        thinkingTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> tickThinking()));
        thinkingTimeline.setCycleCount(Animation.INDEFINITE);
        thinkingTimeline.play();

        thinkingBob = Animations.startBobbing(logo, -4, 650);

        Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
    }

    private void tickThinking() {
        long sec = (System.nanoTime() - thinkingStartNanos) / 1_000_000_000L;

        Phase phase = PHASES.get(0);
        for (Phase p : PHASES) {
            if (sec >= p.fromSecond()) phase = p;
        }
        thinkingTitle.setText(phase.text());
        thinkingTimer.setText("Waiting " + formatClock(sec));

        if (phase.scene() != currentScene) {
            if (stopScene != null) stopScene.run();
            currentScene = phase.scene();
            stopScene = ThinkingScenes.play(thinkingStage, currentScene);
        }
    }

    private Node createPawPrint(int index) {
        Ellipse pad = new Ellipse(0, 4, 6.5, 5);
        Circle t1 = new Circle(-7, -3.5, 2.6);
        Circle t2 = new Circle(-2.6, -8, 2.6);
        Circle t3 = new Circle(2.6, -8, 2.6);
        Circle t4 = new Circle(7, -3.5, 2.6);

        for (Shape s : List.of(pad, t1, t2, t3, t4)) {
            s.getStyleClass().add("paw-print");
        }

        Group paw = new Group(pad, t1, t2, t3, t4);
        paw.setRotate(index % 2 == 0 ? 18 : -18);       // alternate left/right foot
        paw.setTranslateY(index % 2 == 0 ? 4 : -4);
        return paw;
    }

    private void hideThinking() {
        if (thinkingRow == null) return;

        if (thinkingTimeline != null) thinkingTimeline.stop();
        if (thinkingBob != null) thinkingBob.stop();

        if (stopScene != null) stopScene.run();
        stopScene = null;
        currentScene = -1;
        thinkingStage = null;

        messagesContainer.getChildren().remove(thinkingRow);

        thinkingRow = null;
        thinkingTimeline = null;
        thinkingBob = null;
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

    // HEADER METHODS (AGENT TRACE + DATA TAB + CLEAR MEMORY)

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

    @FXML
    public void handleClearMemory() {
        if (model.busyProperty().get() || awaitingConfirmation) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Agent Paw will forget this conversation.", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Clear memory?");
        if (confirm.showAndWait().filter(b -> b == ButtonType.YES).isEmpty()) return;

        onClearMemory();       // you already have this: deletes the memory file, logs it, adds a "Memory cleared" bubble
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
        // if the confirmation is still needed from the structured result (appointment extractor), users shouldnt be able to send
        if (awaitingConfirmation) return;
        sendCurrentMessage();
    }

    private void sendCurrentMessage() {
        if (model.busyProperty().get()) return;
        String text = messageInput.getText();
        if (text == null || text.isBlank()) return;
        onSend(text.strip());
        messageInput.clear();
    }

    // CANCEL MESSAGE
    @FXML
    public void handleCancel() {
        onCancel();
    }

    private void showCancelButton(boolean show) {
        cancelButton.setVisible(show);
        cancelButton.setManaged(show);
    }

    // ANIMATIONS
    @FXML
    public void initialize() {
        // Enter sends, Shift+Enter inserts a new line
        messageInput.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() != KeyCode.ENTER) return;
            e.consume();
            if (e.isShiftDown()) {
                messageInput.replaceSelection("\n");
            } else {
                sendCurrentMessage();
            }
        });

        // grow with the text, up to 5 rows
        messageInput.textProperty().addListener((obs, old, text) -> {
            int lines = text == null ? 1 : text.split("\n", -1).length;
            messageInput.setPrefRowCount(Math.max(1, Math.min(lines, 5)));
        });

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
        // wait for confirmation first if a structured output already is awaiting confirmation
        if (text == null || text.isBlank() || model.busyProperty().get() || awaitingConfirmation) {
            return;
        }
        String user = model.userIdProperty().get().trim();
        model.add(ConversationModel.Role.USER, "[" + runtime.module().structuredActionLabel() + "] " + text);

        run(() -> runtime.module().runStructured(user, text), result -> {
            if (result.committable()) {
                // logging the trace happens only if they click confirm on the confirmation card
                showConfirmCard(user, result);
            } else {
                // in case the user gives an ambiguous prompt to try to extract from: ex. "I still need: ..."
                model.add(ConversationModel.Role.SYSTEM, result.summary());
            }
        });
    }

    // confirmation card for structured output
    private void showConfirmCard(String user, StructuredResult result) {
        Label title = new Label("Please confirm your booking!");
        title.getStyleClass().add("section-title");

        Label body = new Label(result.summary());
        body.setWrapText(true);
        body.setMaxWidth(420);
        body.setTextAlignment(javafx.scene.text.TextAlignment.LEFT);
        body.getStyleClass().add("body-text");

        Button reject = new Button("Cancel");
        reject.getStyleClass().add("btn-secondary");
        Button confirm = new Button("Confirm");
        confirm.getStyleClass().add("btn-primary");

        HBox buttons = new HBox(10, reject, confirm);
        buttons.setAlignment(Pos.CENTER);

        VBox card = new VBox(12, title, body, buttons);
        card.setAlignment(Pos.CENTER);
        card.setMaxWidth(460);
        card.getStyleClass().add("confirm-card");

        HBox row = new HBox(card);
        row.setAlignment(Pos.CENTER);

        confirm.setOnAction(e -> resolveConfirmation(row, user, result, true));
        reject.setOnAction(e -> resolveConfirmation(row, user, result, false));

        setAwaitingConfirmation(true);
        appendRow(row, true);

        // scroll chat to the bottom
        Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
    }

    private void resolveConfirmation(Node row, String user, StructuredResult result, boolean yes) {
        // removing it also stops double clicks
        messagesContainer.getChildren().remove(row);
        setAwaitingConfirmation(false);

        // commit to trace on confirmation
        runtime.trace().log("structured.confirm", Map.of("user", user, "confirmed", yes));

        if (yes) {
            run(result.commit(), done -> model.add(ConversationModel.Role.SYSTEM, done));
        } else {
            model.add(ConversationModel.Role.SYSTEM, "Not committed.");
        }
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
        final long started = System.nanoTime();
        waitStartNanos = started;                      // add (before busy is set to true)
        model.busyProperty().set(true);
        task.setOnSucceeded(e -> {
            model.busyProperty().set(false);           // removes the thinking bubble
            pendingElapsedMs = (System.nanoTime() - started) / 1_000_000L;   // add
            onSuccess.accept(task.getValue());
            pendingElapsedMs = null;                   // add (so a SYSTEM entry never consumes it)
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
                return "House rule " + rv.getMessage();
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
