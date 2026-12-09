package my.edu.taylors.ap.ui.groomer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class GroomerScheduleController implements Navigable {

    private static final int MAX_UPCOMING_SHOWN = 6;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mma", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    @FXML private GridPane calendarGrid;
    @FXML private Label monthYearLabel;
    @FXML private VBox upcomingSidebarList;

    private Navigator navigator;

    // calendar
    private int year;
    private int month;

    private List<Appointment> myAppointments;   // only this groomer's
    private List<Pet> pets;
    private List<Owner> owners;
    private List<GroomService> services;

    // icons
    private final Image petIcon = icon("my_pets_logo.png");
    private final Image clockIcon = icon("my_appointments_logo.png");
    private final Image calendarIcon = icon("appointment/calendar.png");
    private final Image personIcon = icon("appointment/person.png");

    @Override
    public void setNavigator(Navigator navigator) {
        try {
            this.navigator = navigator;

            String groomerName = navigator.getSession().getCurrentGroomer().name();

            pets = navigator.getSession().getPetStore().findAll();
            owners = navigator.getSession().getOwners();
            services = navigator.getSession().getServices();

            myAppointments = new ArrayList<>();
            for (Appointment a : navigator.getSession().getAppointmentStore().findAll()) {
                if (a.groomer().equalsIgnoreCase(groomerName)) myAppointments.add(a);
            }

            YearMonth current = YearMonth.now();
            year = current.getYear();
            month = current.getMonthValue();

            loadCalendar();
            loadUpcomingAppointments();

        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }

        // PLAY ANIMATIONS (always last, after all the logic)
        List<Node> items = new ArrayList<>();
        items.addAll(calendarCells());
        items.addAll(upcomingSidebarList.getChildren());
        Animations.playStaggeredEntrance(items, 320, 18, 10);
    }

    // ---------------------------------------------------
    // FXML EVENTS
    // ---------------------------------------------------

    @FXML
    public void handlePrevMonth() {
        if (month == 1) {
            year--;
            month = 12;
        } else month--;

        loadCalendar();
        Animations.playStaggeredEntrance(calendarCells(), 320, 18, 10);
    }

    @FXML
    public void handleNextMonth() {
        if (month == 12) {
            year++;
            month = 1;
        } else month++;

        loadCalendar();
        Animations.playStaggeredEntrance(calendarCells(), 320, 18, 10);
    }

    // ---------------------------------------------------
    // UPCOMING SIDEBAR
    // ---------------------------------------------------

    private void loadUpcomingAppointments() {
        upcomingSidebarList.getChildren().clear();

        LocalDateTime now = LocalDateTime.now();

        List<Appointment> upcoming = new ArrayList<>();
        for (Appointment a : myAppointments) {
            LocalDateTime end = LocalDateTime.of(LocalDate.parse(a.date()), LocalTime.parse(a.end()));
            if (end.isAfter(now)) upcoming.add(a);
        }

        upcoming.sort(Comparator.comparing((Appointment a) -> LocalDate.parse(a.date()))
                .thenComparing(a -> LocalTime.parse(a.start())));

        if (upcoming.isEmpty()) {
            Label none = new Label("No upcoming appointments.");
            none.getStyleClass().add("appt-detail");
            upcomingSidebarList.getChildren().add(none);
            return;
        }

        int shown = 0;
        for (Appointment a : upcoming) {
            if (shown++ == MAX_UPCOMING_SHOWN) break;
            upcomingSidebarList.getChildren().add(buildUpcomingCard(a));
        }
    }

    private HBox buildUpcomingCard(Appointment a) {
        Pet pet = findPet(a.petId());

        Label title = new Label(pet == null ? a.petId() : pet.name());
        title.getStyleClass().add("appt-title");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label chevron = new Label("\u25BC");
        chevron.getStyleClass().add("appt-chevron");

        HBox titleRow = new HBox(title, chevron);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.setStyle("-fx-cursor: hand;");

        Label details = new Label("Details");
        details.getStyleClass().add("appt-section-label");

        String date = LocalDate.parse(a.date()).format(DATE_FORMAT);
        String time = LocalTime.parse(a.start()).format(TIME_FORMAT).toLowerCase()
                + " - " + LocalTime.parse(a.end()).format(TIME_FORMAT).toLowerCase();

        VBox detailRows = new VBox(3,
                detailRow(petIcon, pet == null ? "" : pet.breed()),
                detailRow(personIcon, ownerName(a.ownerId())),
                detailRow(clockIcon, time),
                detailRow(calendarIcon, date));

        // everything that collapses
        VBox collapsible = new VBox(9, details, detailRows);

        // click the title row to collapse / expand
        titleRow.setOnMouseClicked(event -> {
            boolean show = !collapsible.isVisible();
            collapsible.setVisible(show);
            collapsible.setManaged(show);
            chevron.setText(show ? "\u25BC" : "\u25B6");
        });

        VBox info = new VBox(9, titleRow, collapsible);
        HBox.setHgrow(info, Priority.ALWAYS);

        Region stripe = new Region();
        stripe.getStyleClass().addAll("appt-stripe", serviceColour("appt-stripe", a.serviceCode()));
        stripe.setPrefWidth(5);
        stripe.setMinWidth(5);

        HBox card = new HBox(stripe, info);
        card.getStyleClass().add("appt-card");
        card.setSpacing(9);
        return card;
    }

    private HBox detailRow(Image icon, String text) {
        ImageView view = new ImageView(icon);
        view.setFitWidth(14);
        view.setFitHeight(14);
        view.setPreserveRatio(true);

        Label label = new Label(text);
        label.getStyleClass().add("appt-detail");

        HBox row = new HBox(3, view, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ---------------------------------------------------
    // CALENDAR
    // ---------------------------------------------------

    private void loadCalendar() {
        // clear previous month's cells (row 0 holds the Mon-Sun headers)
        calendarGrid.getChildren().removeIf(node -> {
            Integer rowIndex = GridPane.getRowIndex(node);
            return rowIndex != null && rowIndex > 0;
        });

        if (calendarGrid.getRowConstraints().size() > 1) {
            calendarGrid.getRowConstraints().subList(1, calendarGrid.getRowConstraints().size()).clear();
        }

        YearMonth calendarYearMonth = YearMonth.of(year, month);
        LocalDate firstDayOfMonth = calendarYearMonth.atDay(1);
        int lastDayOfMonth = calendarYearMonth.lengthOfMonth();

        monthYearLabel.setText(calendarYearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));

        // calendar week starts on Monday (Mon = 0 ... Sun = 6)
        int startCol = firstDayOfMonth.getDayOfWeek().getValue() - 1;
        int col = startCol;
        int row = 1;

        for (int emptyCol = 0; emptyCol < startCol; emptyCol++) {
            calendarGrid.add(createEmptyCell(), emptyCol, 1);
        }

        for (int i = 1; i <= lastDayOfMonth; i++) {
            Label dayNumber = new Label(Integer.toString(i));
            dayNumber.getStyleClass().add("calendar-day-number");

            LocalDate date = LocalDate.of(year, month, i);

            List<Appointment> todays = new ArrayList<>();
            for (Appointment a : myAppointments) {
                if (LocalDate.parse(a.date()).equals(date)) todays.add(a);
            }
            todays.sort(Comparator.comparing(a -> LocalTime.parse(a.start())));

            VBox cell = new VBox();
            cell.getStyleClass().add("calendar-cell");
            styleGridCell(cell);
            cell.getChildren().add(dayNumber);

            // many appointments on one day scroll inside the cell instead of stretching it
            List<VBox> pills = generateEventPills(todays);
            if (!pills.isEmpty()) {
                VBox pillBox = new VBox(4);
                pillBox.getChildren().addAll(pills);

                ScrollPane pillScroll = new ScrollPane(pillBox);
                pillScroll.getStyleClass().add("cell-scroll");
                pillScroll.setFitToWidth(true);
                pillScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                pillScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                pillScroll.setMinHeight(0);
                pillScroll.setPrefHeight(0);
                VBox.setVgrow(pillScroll, Priority.ALWAYS);

                cell.getChildren().add(pillScroll);
            }

            calendarGrid.add(cell, col, row);

            col++;
            if (col > 6) {
                col = 0;
                row++;
            }
        }

        // fill the rest of the last week with muted cells
        int lastUsedRow = (col == 0) ? row - 1 : row;
        if (col != 0) {
            while (col <= 6) {
                calendarGrid.add(createEmptyCell(), col, row);
                col++;
            }
        }

        for (int r = 1; r <= lastUsedRow; r++) {
            RowConstraints rc = new RowConstraints();
            rc.setMinHeight(75);
            rc.setPrefHeight(100);
            rc.setVgrow(Priority.ALWAYS);
            calendarGrid.getRowConstraints().add(rc);
        }
    }

    private List<VBox> generateEventPills(List<Appointment> appointments) {
        List<VBox> pills = new ArrayList<>();

        for (Appointment a : appointments) {
            Label title = new Label(serviceName(a.serviceCode()));
            title.getStyleClass().add("event-pill-title");

            Pet pet = findPet(a.petId());
            Label petDetail = iconLabel(pet == null ? a.petId() : pet.name(), petIcon);

            String time = LocalTime.parse(a.start()).format(TIME_FORMAT).toLowerCase()
                    + " - " + LocalTime.parse(a.end()).format(TIME_FORMAT).toLowerCase();
            Label timeDetail = iconLabel(time, clockIcon);

            VBox pill = new VBox(title, petDetail, timeDetail);
            pill.getStyleClass().addAll("event-pill", serviceColour("event-pill", a.serviceCode()));
            pills.add(pill);
        }

        return pills;
    }

    private Label iconLabel(String text, Image icon) {
        ImageView view = new ImageView(icon);
        view.setFitWidth(13);
        view.setFitHeight(13);
        view.setPreserveRatio(true);

        Label label = new Label(text, view);
        label.setGraphicTextGap(5);
        label.getStyleClass().add("event-pill-detail");
        return label;
    }

    private VBox createEmptyCell() {
        VBox cell = new VBox();
        cell.getStyleClass().addAll("calendar-cell", "calendar-cell-muted");
        styleGridCell(cell);
        return cell;
    }

    private void styleGridCell(VBox cell) {
        cell.setMinWidth(0);   // stops long text stretching one column wider than the others
        cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        GridPane.setVgrow(cell, Priority.ALWAYS);
    }

    // every day cell (not the header row), for the stagger animation
    private List<Node> calendarCells() {
        List<Node> cells = new ArrayList<>();
        for (Node n : calendarGrid.getChildren()) {
            Integer r = GridPane.getRowIndex(n);
            if (r != null && r > 0) cells.add(n);
        }
        return cells;
    }

    // ---------------------------------------------------
    // LOOKUPS
    // ---------------------------------------------------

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

    private String serviceColour(String type, String serviceCode) {
        if (type.equalsIgnoreCase("event-pill")) {
            return switch (serviceCode) {
                case "FULL" -> "event-pill-full";
                case "BATH" -> "event-pill-bath";
                case "NAIL" -> "event-pill-nail";
                case "DESHED" -> "event-pill-deshed";
                default -> "";
            };
        }
        return switch (serviceCode) {
            case "FULL" -> "appt-stripe-full";
            case "BATH" -> "appt-stripe-bath";
            case "NAIL" -> "appt-stripe-nail";
            case "DESHED" -> "appt-stripe-deshed";
            default -> "";
        };
    }

    private Image icon(String file) {
        return new Image(getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/" + file));
    }
}