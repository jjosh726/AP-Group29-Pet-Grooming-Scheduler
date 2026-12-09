package my.edu.taylors.ap.ui.owner;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.*;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.ChildNavigable;
import my.edu.taylors.ap.ui.MainLayoutController;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MyAppointmentsController implements Navigable, ChildNavigable {

    @FXML private GridPane calendarGrid;
    @FXML private Label monthYearLabel;

    @FXML private HBox calendarViewContainer;
    @FXML private VBox upcomingSidebarList;
    @FXML private VBox previousSidebarList;

    @FXML private VBox fullListViewContainer;
    @FXML private FlowPane previousFullGrid;
    @FXML private FlowPane upcomingFullGrid;

    private MainLayoutController mainLayout;
    private Navigator navigator;

    // calendar
    private int year;
    private int month;

    private List<Appointment> myAppointments;
    private List<Pet> myPets;
    private List<GroomService> services;

    // implement navigable
    @Override
    public void setNavigator(Navigator navigator) {
        try {
            this.navigator = navigator;

            myAppointments = navigator.getSession().getMyAppointments();
            myPets = navigator.getSession().getMyPets();
            services = navigator.getSession().getServices();

            // get current year and month
            YearMonth currentYearMonth = YearMonth.now();

            year = currentYearMonth.getYear();
            month = currentYearMonth.getMonthValue();

            // pass year, month + list of appointments into the calendar
            loadCalendar();

            loadUpcomingAndPreviousAppointment();
            loadAllAppointments();

            playCalendarAnimation();
        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
        }
    }

    // implement childNavigable
    @Override
    public void setMainLayout(MainLayoutController mainLayout) {
        this.mainLayout = mainLayout;
    }

    // fxml events
    @FXML
    public void handlePrevMonth() {

        // if month goes before january, set to prev year
        if (month == 1)  {
            year--;
            month = 12;
        }
        else month--;

        loadCalendar();

        playCalendarAnimationWithoutSidebar();
    }

    @FXML
    public void handleNextMonth() {

        // if month goes after december, set to next year
        if (month == 12)  {
            year++;
            month = 1;
        }
        else month++;

        loadCalendar();

        playCalendarAnimationWithoutSidebar();
    }

    @FXML
    public void handleShowFullList() {
        calendarViewContainer.setVisible(false);
        calendarViewContainer.setManaged(false);

        fullListViewContainer.setVisible(true);
        fullListViewContainer.setManaged(true);

        playFullListAnimation();
    }

    @FXML
    public void handleBookNewAppointment() {
        mainLayout.navigateTo("owner/BookAppointment.fxml");
    }

    @FXML
    public void handleBackToCalendar() {
        calendarViewContainer.setVisible(true);
        calendarViewContainer.setManaged(true);

        fullListViewContainer.setVisible(false);
        fullListViewContainer.setManaged(false);

        playCalendarAnimation();
    }

    // ---------------------------------------------------
    // ICON LOADING
    // ---------------------------------------------------

    // get the icons from resources
    private final Image petIcon = new Image(
            getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/my_pets_logo.png")
    );
    private final Image clockIcon = new Image(
            getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/my_appointments_logo.png")
    );
    private final Image calendarIcon = new Image(
            getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/appointment/calendar.png")
    );
    private final Image personIcon = new Image(
            getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/appointment/person.png")
    );
    private final Image priceIcon = new Image(
            getClass().getResourceAsStream("/my/edu/taylors/ap/ui/assets/logo/prices_and_services_logo.png")
    );

    // ---------------------------------------------------
    // APPOINTMENT METHODS
    // ---------------------------------------------------

    public void loadUpcomingAndPreviousAppointment() {
        // find upcoming appointment
        LocalDate  today = LocalDate.now();

        Appointment previous = null;
        Appointment upcoming = null;

        for (Appointment a : myAppointments) {
            LocalDate date = LocalDate.parse(a.date());

            if (date.isBefore(today)) {
                // Keep the largest (latest) date before today
                if (previous == null || date.isAfter(LocalDate.parse(previous.date()))) {
                    previous = a;
                }
            } else {
                // Today or future: keep the smallest (earliest) date
                if (upcoming == null || date.isBefore(LocalDate.parse(upcoming.date()))) {
                    upcoming = a;
                }
            }
        }

        upcomingSidebarList.getChildren().add(
                loadAppointment(upcoming, true)
        );

        previousSidebarList.getChildren().add(
                loadAppointment(previous, false)
        );
    }

    public void loadAllAppointments() {
        LocalDate  today = LocalDate.now();

        for (Appointment a : myAppointments) {
            LocalDate date = LocalDate.parse(a.date());

            if (date.isBefore(today)) {
                previousFullGrid.getChildren().add(
                        loadAppointment(a, false)
                );
            } else {
                upcomingFullGrid.getChildren().add(
                        loadAppointment(a, true)
                );
            }
        }
    }

    public HBox loadAppointment(Appointment a, boolean isCancellable) {
        if (a == null) {
            return new HBox();
        }

        VBox mainInformationContainer = new VBox();
        mainInformationContainer.setSpacing(9);
        HBox.setHgrow(mainInformationContainer, Priority.ALWAYS);

        try {
            // get service and pet
            GroomService service = getService(a.serviceCode());
            Pet pet = getPet(a.petId());

            String date = LocalDate.parse(a.date()).format(
                    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
            );

            // parse start and end times
            LocalTime startTime = LocalTime.parse(a.start());
            LocalTime endTime = LocalTime.parse(a.end());

            // create formatter, convert 08:00 to 8:00AM for example
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mma");

            // convert to string in 8:00AM type of format
            String startTimeString = startTime.format(formatter);
            String endTimeString = endTime.format(formatter);

            Label apptTitle = new Label(service.name());
            apptTitle.getStyleClass().add("appt-title");

            Label details = new Label("Details");
            details.getStyleClass().add("appt-section-label");

            // pricing
            Label pricing = new Label("Pricing");
            pricing.getStyleClass().add("appt-section-label");

            mainInformationContainer.getChildren().addAll(
                apptTitle,
                details,
                new VBox(9,
                    loadApptDetail(petIcon, pet.name()),
                    loadApptDetail(personIcon, a.groomer()),
                    loadApptDetail(clockIcon, startTimeString + " - " + endTimeString),
                    loadApptDetail(calendarIcon, date)
                ),
                pricing,
                loadApptDetail(priceIcon, Money.rm(a.priceSen()))
            );

            if (isCancellable) {
                Separator seperator = new Separator();
                seperator.getStyleClass().add("table-line");

                Button cancel = new Button("Cancel");
                cancel.getStyleClass().add("appt-action-button");
                cancel.setOnAction(event -> cancelAppointment(a));

                Button reschedule = new Button("Reschedule");
                reschedule.getStyleClass().add("appt-action-button");
                reschedule.setOnAction(event -> rescheduleAppointment(a));

                HBox actionContainer = new HBox(6, cancel, reschedule);
                actionContainer.setAlignment(Pos.CENTER);

                mainInformationContainer.getChildren().addAll(seperator, actionContainer);
            }

        } catch (Exception e) {
            Alert al = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            al.setHeaderText("Error Occured.");
            al.showAndWait();
            Platform.exit();
        }

        Region apptStripe = new Region();
        apptStripe.getStyleClass().addAll(
                "appt-stripe",
                getServiceColour("appt-stripe", a.serviceCode())
        );
        apptStripe.setPrefWidth(5);
        apptStripe.minWidth(5);

        HBox apptCard = new HBox(apptStripe, mainInformationContainer);
        apptCard.getStyleClass().add("appt-card");
        apptCard.setSpacing(9);
        apptCard.setPrefWidth(244);

        return apptCard;
    }

    public HBox loadApptDetail(Image icon, String text) {

        ImageView iconView = new ImageView(icon);
        iconView.setFitWidth(14);
        iconView.setFitHeight(14);
        iconView.setPreserveRatio(true);

        Label label = new Label(text);
        label.getStyleClass().add("appt-detail");

        HBox detailContainer = new HBox(
                3,
                iconView,
                label
        );

        detailContainer.setAlignment(Pos.CENTER_LEFT);

        return detailContainer;
    }

    // ---------------------------------------------------
    // CALENDAR METHODS
    // ---------------------------------------------------

    public void loadCalendar() {
        // Clear previous month's cells (keep row 0 if that's where your Mon-Sun headers live)
        calendarGrid.getChildren().removeIf(node -> {
            Integer rowIndex = GridPane.getRowIndex(node);
            return rowIndex != null && rowIndex > 0;
        });

        // Clear old week RowConstraints
        if (calendarGrid.getRowConstraints().size() > 1) {
            calendarGrid.getRowConstraints().subList(1, calendarGrid.getRowConstraints().size()).clear();
        }


        // turn the year and month into an  object
        YearMonth calendarYearMonth = YearMonth.of(year, month);
        LocalDate firstDayOfMonth = calendarYearMonth.atDay(1);
        int lastDayOfMonth = calendarYearMonth.lengthOfMonth();


        // change year and month title
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM yyyy");
        String formatted = calendarYearMonth.format(formatter);

        monthYearLabel.setText(formatted);

        // Starting column (0 to 6) for the 1st of the month:
        // calendar week starts on MONDAY (Mon = 0 ... Sun = 6):
        int startCol = firstDayOfMonth.getDayOfWeek().getValue() - 1;

        int col = startCol;
        int row = 1;

        // Add muted cells before the 1st of the month
        for (int emptyCol = 0; emptyCol < startCol; emptyCol++) {
            calendarGrid.add(createEmptyCell(), emptyCol, 1);
        }

        for (int i = 1; i <= lastDayOfMonth; i++ ) {
            // create the calendar day number label
            Label calendarDayNumber = new Label(Integer.toString(i));
            calendarDayNumber.getStyleClass().add("calendar-day-number");

            // parse the date into a localdate object
            LocalDate date = LocalDate.of(year, month, i);

            List<Appointment> todaysAppointments = new ArrayList<>();

            // check if any appointments fall on this day
            for (Appointment a : myAppointments) {
                if (LocalDate.parse(a.date()).equals(date)) {
                    todaysAppointments.add(a);
                }
            }


            VBox calendarCell = new VBox();
            calendarCell.getStyleClass().add("calendar-cell");
            styleGridCell(calendarCell);
            calendarCell.getChildren().add(calendarDayNumber);


            // one day may have multiple events
            // they scroll inside the cell instead of stretching it
            List<VBox> eventPills = generateEventPills(todaysAppointments);
            if (!eventPills.isEmpty()) {
                VBox pillBox = new VBox(4);
                pillBox.getChildren().addAll(eventPills);

                ScrollPane pillScroll = new ScrollPane(pillBox);
                pillScroll.getStyleClass().add("cell-scroll");
                pillScroll.setFitToWidth(true);
                pillScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                pillScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                pillScroll.setMinHeight(0);      // lets the cell keep its row height
                pillScroll.setPrefHeight(0);
                VBox.setVgrow(pillScroll, Priority.ALWAYS);

                calendarCell.getChildren().add(pillScroll);
            }

            calendarGrid.add(calendarCell, col, row);

            col++;
            if (col > 6) {
                col = 0;
                row++;
            }
        }

        // Fill remaining cells in the final week row with muted cells
        int lastUsedRow = (col == 0) ? row - 1 : row;
        if (col != 0) {
            while (col <= 6) {
                calendarGrid.add(createEmptyCell(), col, row);
                col++;
            }
        }

        // Stretch all week rows equally so the calendar fills the full panel height
        for (int r = 1; r <= lastUsedRow; r++) {
            RowConstraints rowConstraint = new RowConstraints();
            rowConstraint.setMinHeight(75);
            rowConstraint.setPrefHeight(100);
            rowConstraint.setVgrow(Priority.ALWAYS);
            calendarGrid.getRowConstraints().add(rowConstraint);
        }
    }

    private VBox createEmptyCell() {
        VBox emptyCell = new VBox();
        emptyCell.getStyleClass().addAll("calendar-cell", "calendar-cell-muted");
        styleGridCell(emptyCell);
        return emptyCell;
    }

    private void styleGridCell(VBox cell) {
        cell.setMinWidth(0); // Prevents long event text from stretching one column wider than others
        cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        GridPane.setVgrow(cell, Priority.ALWAYS);
    }

    public List<VBox> generateEventPills(List<Appointment> appointments)  {
        List<VBox> eventPills = new ArrayList<>();

        try {
            for (Appointment a : appointments) {
                // get the service
                GroomService service = getService(a.serviceCode());

                // title label
                Label title = new Label(service.name());
                title.getStyleClass().add("event-pill-title");

                Label nameDetail = createIconLabel(
                        getPet(a.petId()).name(),
                        petIcon
                );

                // parse start and end times
                LocalTime startTime = LocalTime.parse(a.start());
                LocalTime endTime = LocalTime.parse(a.end());

                // create formatter, convert 08:00 to 8:00AM for example
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("h:mma");

                // convert to string in 8:00AM type of format
                String startTimeString = startTime.format(formatter);
                String endTimeString = endTime.format(formatter);

                Label timeDetail = createIconLabel(
                        startTimeString + " - " + endTimeString,
                        clockIcon
                );

                VBox eventPill = new VBox(title, nameDetail, timeDetail);
                eventPill.getStyleClass().addAll(
                        "event-pill",
                        getServiceColour("event-pill", service.code())
                );

                eventPills.add(eventPill);
            }
        } catch (Exception e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Error Occured.");
            a.showAndWait();
            Platform.exit();
        }

        return eventPills;
    }

    // logo + label next to it
    private Label createIconLabel(String text, Image icon) {
        ImageView iconView = new ImageView(icon);
        iconView.setFitWidth(13);
        iconView.setFitHeight(13);
        iconView.setPreserveRatio(true);

        Label label = new Label(text, iconView); // Sets both text and left-side graphic
        label.setGraphicTextGap(5);
        label.getStyleClass().add("event-pill-detail");
        return label;
    }

    // ---------------------------------------------------
    // UTILITY METHODS
    // ---------------------------------------------------

    public GroomService getService(String serviceCode) throws GroomServiceNotFoundException {

        for (GroomService gs : services) {
            if (gs.code().equalsIgnoreCase(serviceCode)) {
                return gs;
            }
        }

        throw new GroomServiceNotFoundException(serviceCode);
    }

    public Pet getPet(String petId) throws PetNotFoundException {

        for (Pet p : myPets) {
            if (p.petId().equalsIgnoreCase(petId)) {
                return p;
            }
        }

        throw new PetNotFoundException(petId);
    }

    public String getServiceColour(String type, String serviceCode) {
        // each service has diff colour
        if (type.equalsIgnoreCase("event-pill"))
            return switch (serviceCode) {
                case "FULL" -> "event-pill-full";
                case "BATH" -> "event-pill-bath";
                case "NAIL" -> "event-pill-nail";
                case "DESHED" -> "event-pill-deshed";
                default -> "";
            };
        else {
            return switch (serviceCode) {
                case "FULL" -> "appt-stripe-full";
                case "BATH" -> "appt-stripe-bath";
                case "NAIL" -> "appt-stripe-nail";
                case "DESHED" -> "appt-stripe-deshed";
                default -> "";
            };
        }
    }

    // ---------------------------------------------------
    // CANCEL AND RESCHEDULING
    // -----------------------------------------------------

    public void cancelAppointment(Appointment a) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel this appointment?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(b -> b == ButtonType.YES).isEmpty()) return;

        try {
            var store = navigator.getSession().getAppointmentStore();
            List<Appointment> all = store.findAll();
            all.removeIf(x -> x.appointmentId().equalsIgnoreCase(a.appointmentId()));
            store.saveAll(all);

            mainLayout.navigateTo("owner/MyAppointments.fxml");   // reload so the list refreshes
        } catch (DataAccessException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    public void rescheduleAppointment(Appointment a) {
        navigator.getSession().setPendingReschedule(a);
        mainLayout.navigateTo("owner/BookAppointment.fxml");
    }

    // ---------------------------------------------------
    // ANIMATIONS
    // ---------------------------------------------------

    // calendar view: header, then calendar cells, then the sidebar cards
    private void playCalendarAnimation() {
        List<Node> items = new ArrayList<>();

        // week rows of the calendar (row 0 is the Mon-Sun header)
        for (int r = 1; r < calendarGrid.getRowConstraints().size(); r++) {
            final int row = r;
            calendarGrid.getChildren().stream()
                    .filter(n -> GridPane.getRowIndex(n) != null && GridPane.getRowIndex(n) == row)
                    .forEach(items::add);
        }

        // sidebar cards (upcoming + previous)
        items.addAll(upcomingSidebarList.getChildren());
        items.addAll(previousSidebarList.getChildren());

        // cells animate one by one, so keep the stagger small
        Animations.playStaggeredEntrance(items, 320, 18, 10);
    }

    private void playCalendarAnimationWithoutSidebar() {
        List<Node> items = new ArrayList<>();

        // week rows of the calendar (row 0 is the Mon-Sun header)
        for (int r = 1; r < calendarGrid.getRowConstraints().size(); r++) {
            final int row = r;
            calendarGrid.getChildren().stream()
                    .filter(n -> GridPane.getRowIndex(n) != null && GridPane.getRowIndex(n) == row)
                    .forEach(items::add);
        }

        // cells animate one by one, so keep the stagger small
        Animations.playStaggeredEntrance(items, 320, 18, 10);
    }


    // full list view: upcoming cards, then previous cards
    private void playFullListAnimation() {
        List<Node> items = new ArrayList<>();
        items.addAll(upcomingFullGrid.getChildren());
        items.addAll(previousFullGrid.getChildren());

        Animations.playStaggeredEntrance(items, 380, 70, 16);
    }
}
