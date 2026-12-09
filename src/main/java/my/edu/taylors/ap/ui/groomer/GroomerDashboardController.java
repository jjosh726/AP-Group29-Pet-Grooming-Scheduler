package my.edu.taylors.ap.ui.groomer;

import com.sun.tools.javac.Main;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.App;
import my.edu.taylors.ap.scenario.mine.*;
import my.edu.taylors.ap.ui.ChildNavigable;
import my.edu.taylors.ap.ui.MainLayoutController;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GroomerDashboardController implements Navigable, ChildNavigable {

    private static final DateTimeFormatter ROW_TIME = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter CARD_TIME = DateTimeFormatter.ofPattern("h:mma");
    private static final DateTimeFormatter CARD_DATE = DateTimeFormatter.ofPattern("EEE d MMM");

    @FXML private VBox remindersBox;
    @FXML private HBox statCardsRow;
    @FXML private VBox scheduleContainer;
    @FXML private Label welcomeTitleLabel;

    @FXML private Label todayCountLabel;
    @FXML private Label completedCountLabel;
    @FXML private Label nextPetLabel;
    @FXML private Label nextServiceTimeLabel;

    private MainLayoutController mainLayout;
    private Navigator navigator;

    private List<Pet> pets;
    private List<Owner> owners;
    private List<Breed> breeds;
    private List<GroomService> services;

    @Override
    public void setNavigator(Navigator navigator) {
        try {
            this.navigator = navigator;

            Groomer groomer = navigator.getSession().getCurrentGroomer();
            pets = navigator.getSession().getPetStore().findAll();
            owners = navigator.getSession().getOwners();
            breeds = navigator.getSession().getBreeds();
            services = navigator.getSession().getServices();

            welcomeTitleLabel.setText("Hello, " + groomer.name() + "!");

            List<Appointment> myAppointments = new ArrayList<>();
            for (Appointment a : navigator.getSession().getAppointmentStore().findAll()) {
                if (a.groomer().equalsIgnoreCase(groomer.name())) {
                    myAppointments.add(a);
                }
            }

            // sort appointments by earliest first
            myAppointments.sort(Comparator.comparing(
                    (Appointment a) -> LocalDate.parse(a.date()))
                    .thenComparing(a -> LocalTime.parse(a.start())));

            LocalDate today = LocalDate.now();
            LocalDateTime now = LocalDateTime.now();

            // list todays appointments
            List<Appointment> todaysAppointments = new ArrayList<>();
            for (Appointment a : myAppointments) {
                if (LocalDate.parse(a.date()).equals(today)) {
                    todaysAppointments.add(a);
                }
            }

            loadStatCards(myAppointments, todaysAppointments, now);
            loadSchedule(todaysAppointments, now);

        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }

        // animations
        ArrayList<Node> sections = new ArrayList<>();

        for (Node child : statCardsRow.getChildren())
            if (child.isManaged())
                sections.add(child);

        for (Node child : scheduleContainer.getChildren())
            if (child.isManaged())
                sections.add(child);

        sections.add(remindersBox);

        Animations.playStaggeredEntrance(sections, 380, 90, 18);
    }

    private void loadStatCards(
            List<Appointment> myAppointments,
            List<Appointment> todaysAppointments,
            LocalDateTime now
    ) {
        int completed = 0;

        for (Appointment a : todaysAppointments) if (isCompleted(a, now)) completed++;

        todayCountLabel.setText(Integer.toString(todaysAppointments.size()));
        completedCountLabel.setText(Integer.toString(completed));

        // next appointment = the earliest one that hasn't started yet (today or a later day)
        Appointment nextAppointment = null;

        for (Appointment a : myAppointments) {
            LocalDateTime start = LocalDateTime.of(
                    LocalDate.parse(a.date()),
                    LocalTime.parse(a.start())
            );

            if (start.isAfter(now)) {
                nextAppointment = a;
                break;
            }
        }

        // if theres no next appointment today just leave it as
        // "no upcoming appointments"

        if (nextAppointment == null) {
            nextPetLabel.setText("No upcoming appointments");
            nextServiceTimeLabel.setText("");
            return;
        }

        Pet pet = findPet(nextAppointment.petId());
        nextPetLabel.setText(pet == null ? nextAppointment.petId() : pet.name() + " (" + pet.breed() + ")");

        LocalDate date = LocalDate.parse(nextAppointment.date());
        String when = LocalTime.parse(nextAppointment.start()).format(CARD_TIME);
        if (!date.equals(LocalDate.now())) when = date.format(CARD_DATE) + ", " + when;
        nextServiceTimeLabel.setText(serviceName(nextAppointment.serviceCode()) + " | " + when);
    }

    private void loadSchedule(List<Appointment> todays, LocalDateTime now) {
        scheduleContainer.getChildren().clear();

        if (todays.isEmpty()) {
            Label none = new Label("No appointments scheduled for today.");
            none.getStyleClass().add("body-text");
            scheduleContainer.getChildren().add(none);
            return;
        }

        int shown = 0;
        for (Appointment a : todays) {
            if (shown++ == 3) break;
            scheduleContainer.getChildren().add(buildRow(a, isCompleted(a, now)));
        }
    }

    private HBox buildRow(Appointment a, boolean done) {
        Pet pet = findPet(a.petId());
        String petName = pet == null ? a.petId() : pet.name();
        String breedLine = pet == null ? "" : pet.breed() + "  |  " + sizeLabel(pet.breed());

        // time column: 09:00 AM / - / 10:00 AM
        VBox time = column(170, Pos.CENTER,
                styled("section-title", LocalTime.parse(a.start()).format(ROW_TIME)),
                styled("section-title", "-"),
                styled("section-title", LocalTime.parse(a.end()).format(ROW_TIME)));

        VBox petBox = column(200, Pos.CENTER_LEFT,
                styled("section-title", petName),
                styled("body-text", breedLine));

        VBox ownerBox = column(200, Pos.CENTER_LEFT,
                styled("section-title", "Owner"),
                styled("body-text", ownerName(a.ownerId())));

        Label service = styled("stat-caption", serviceName(a.serviceCode()));
        service.setWrapText(true);
        VBox serviceBox = column(120, Pos.CENTER_LEFT, service);

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);

        HBox row = new HBox(
                time, divider(), petBox, divider(), ownerBox, divider(), serviceBox,
                grow, statusPill(done));
        row.getStyleClass().addAll("schedule-row", done ? "schedule-row-done" : "schedule-row-pending");
        row.setPrefHeight(111);
        return row;
    }

    private HBox statusPill(boolean done) {
        HBox pill = new HBox();
        pill.getStyleClass().add("status-pill");
        pill.setPrefWidth(184);
        pill.setMinWidth(184);
        pill.setAlignment(Pos.CENTER);

        // the icon assets are optional: skipped quietly if the file isn't there yet
        String icon = done ? "status_completed_logo.png" : "status_pending_logo.png";
        InputStream in = getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/" + icon);
        if (in != null) {
            ImageView view = new ImageView(new Image(in));
            view.setFitWidth(25);
            view.setFitHeight(25);
            view.setPreserveRatio(true);
            pill.getChildren().add(view);
        }

        pill.getChildren().add(styled("status-pill-text", done ? "Completed" : "Pending"));
        return pill;
    }

    private Separator divider() {
        Separator s = new Separator(Orientation.VERTICAL);
        s.getStyleClass().add("vertical-divider");
        s.setPrefHeight(80);
        return s;
    }

    private VBox column(double width, Pos alignment, Node... children) {
        VBox box = new VBox(children);
        box.setPrefWidth(width);
        box.setMinWidth(width);
        box.setAlignment(alignment);
        return box;
    }

    private Label styled(String styleClass, String text) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    // check if appointment is already completed
    private boolean isCompleted(Appointment a, LocalDateTime now) {
        return LocalDateTime.of(LocalDate.parse(a.date()), LocalTime.parse(a.end())).isBefore(now);
    }

    private Pet findPet(String petId) {
        for (Pet p : pets) if (p.petId().equalsIgnoreCase(petId)) return p;
        return null;
    }

    private String ownerName(String ownerId) {
        for (Owner o : owners) if (o.ownerId().equalsIgnoreCase(ownerId)) return o.name();
        return ownerId;
    }

    private String serviceName(String code) {
        for (GroomService s : services) if (s.code().equalsIgnoreCase(code)) return s.name();
        return code;
    }

    private String sizeLabel(String breedName) {
        for (Breed b : breeds) {
            if (b.breed().equalsIgnoreCase(breedName)) {
                return switch (b.size().trim().toUpperCase()) {
                    case "S" -> "Small";
                    case "M" -> "Medium";
                    case "L" -> "Large";
                    case "XL" -> "Extra Large";
                    default -> b.size();
                };
            }
        }
        return "";
    }


    @Override
    public void setMainLayout(MainLayoutController mainLayout) {
        this.mainLayout = mainLayout;
    }

    @FXML
    public void handleViewSchedule() {
        mainLayout.navigateTo("groomer/GroomerSchedule.fxml");
    }

    @FXML
    public void handleViewCompletedVisits() {
        mainLayout.navigateTo("groomer/CompletedVisits.fxml");
    }

    @FXML
    public void handleGoToNextAppointment() {
        mainLayout.navigateTo("groomer/GroomerSchedule.fxml");
    }

}
