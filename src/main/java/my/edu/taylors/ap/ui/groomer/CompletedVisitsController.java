package my.edu.taylors.ap.ui.groomer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.mine.Appointment;
import my.edu.taylors.ap.scenario.mine.Breed;
import my.edu.taylors.ap.scenario.mine.GroomService;
import my.edu.taylors.ap.scenario.mine.MyGroomingRules;
import my.edu.taylors.ap.scenario.mine.Owner;
import my.edu.taylors.ap.scenario.mine.Pet;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class CompletedVisitsController implements Navigable {

    private static final int PAST_WEEK_DAYS = 7;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mma", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    @FXML private HBox pastWeekList;
    @FXML private FlowPane previousFullGrid;

    private List<Pet> pets;
    private List<Owner> owners;
    private List<Breed> breeds;
    private List<GroomService> services;
    private MyGroomingRules rules;

    private final Image petIcon = icon("my_pets_logo.png");
    private final Image clockIcon = icon("my_appointments_logo.png");
    private final Image calendarIcon = icon("appointment/calendar.png");
    private final Image personIcon = icon("appointment/person.png");

    @Override
    public void setNavigator(Navigator navigator) {
        try {
            String groomerName = navigator.getSession().getCurrentGroomer().name();

            pets = navigator.getSession().getPetStore().findAll();
            owners = navigator.getSession().getOwners();
            breeds = navigator.getSession().getBreeds();
            services = navigator.getSession().getServices();
            rules = navigator.getSession().getRules();

            LocalDateTime now = LocalDateTime.now();
            LocalDate weekStart = LocalDate.now().minusDays(PAST_WEEK_DAYS);

            // this groomer's finished visits, newest first
            List<Appointment> completed = new ArrayList<>();
            for (Appointment a : navigator.getSession().getAppointmentStore().findAll()) {
                if (!a.groomer().equalsIgnoreCase(groomerName)) continue;

                LocalDateTime end = LocalDateTime.of(LocalDate.parse(a.date()), LocalTime.parse(a.end()));
                if (end.isBefore(now)) completed.add(a);
            }
            completed.sort(Comparator.comparing((Appointment a) -> LocalDate.parse(a.date()))
                    .thenComparing(a -> LocalTime.parse(a.start()))
                    .reversed());

            pastWeekList.getChildren().clear();
            previousFullGrid.getChildren().clear();

            for (Appointment a : completed) {
                if (LocalDate.parse(a.date()).isBefore(weekStart)) {
                    previousFullGrid.getChildren().add(buildCard(a));
                } else {
                    pastWeekList.getChildren().add(buildCard(a));
                }
            }

            if (pastWeekList.getChildren().isEmpty()) {
                pastWeekList.getChildren().add(emptyLabel("No completed visits this past week."));
            }
            if (previousFullGrid.getChildren().isEmpty()) {
                previousFullGrid.getChildren().add(emptyLabel("No earlier completed visits."));
            }

        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }

        // PLAY ANIMATIONS (always last, after all the logic)
        List<Node> items = new ArrayList<>();
        items.addAll(pastWeekList.getChildren());
        items.addAll(previousFullGrid.getChildren());
        Animations.playStaggeredEntrance(items, 380, 70, 16);
    }

    // ---------------------------------------------------
    // CARD
    // ---------------------------------------------------

    private HBox buildCard(Appointment a) {
        Pet pet = findPet(a.petId());
        GroomService service = findService(a.serviceCode());

        Label title = new Label(service == null ? a.serviceCode() : service.name());
        title.getStyleClass().add("appt-title");

        Label details = new Label("Details");
        details.getStyleClass().add("appt-section-label");

        String time = LocalTime.parse(a.start()).format(TIME_FORMAT).toLowerCase()
                + " - " + LocalTime.parse(a.end()).format(TIME_FORMAT).toLowerCase();

        VBox detailRows = new VBox(3,
                detailRow(petIcon, pet == null ? a.petId() : pet.name()),
                detailRow(personIcon, ownerName(a.ownerId()) + " (" + a.ownerId() + ")"),
                detailRow(clockIcon, time),
                detailRow(calendarIcon, LocalDate.parse(a.date()).format(DATE_FORMAT)));

        Label pricing = new Label("Pricing");
        pricing.getStyleClass().add("appt-section-label");

        Separator line = new Separator();
        line.getStyleClass().add("table-line");

        VBox info = new VBox(9, title, details, detailRows, pricing, priceRows(a, pet, service), line,
                priceRow("Total Price", Money.rm(a.priceSen())));
        HBox.setHgrow(info, Priority.ALWAYS);

        Region stripe = new Region();
        stripe.getStyleClass().addAll("appt-stripe", stripeColour(a.serviceCode()));
        stripe.setPrefWidth(5);
        stripe.setMinWidth(5);

        HBox card = new HBox(stripe, info);
        card.getStyleClass().add("appt-card");
        card.setSpacing(9);
        card.setPrefWidth(244);
        card.setMinWidth(244);
        return card;
    }

    // the appointment only stores the total, so the breakdown is rebuilt: total = base + surcharge - discount
    private VBox priceRows(Appointment a, Pet pet, GroomService service) {
        VBox rows = new VBox(3);
        if (service == null) return rows;

        long base = service.basePriceSen();
        long surcharge = pet == null ? 0 : rules.surchargeSen(sizeOf(pet.breed()));
        long discount = Math.max(0, base + surcharge - a.priceSen());

        rows.getChildren().add(priceRow("Base Price", Money.rm(base)));
        if (discount > 0) {
            rows.getChildren().add(priceRow(
                    "First Visit Discount (" + rules.firstVisitPercent() + "%)",
                    "(" + Money.rm(discount) + ")"));
        }
        rows.getChildren().add(priceRow("Size Surcharge", Money.rm(surcharge)));
        return rows;
    }

    private HBox priceRow(String label, String value) {
        Label name = new Label(label);
        name.getStyleClass().add("appt-detail");

        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);

        Label amount = new Label(value);
        amount.getStyleClass().add("appt-detail");

        return new HBox(name, grow, amount);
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

    private Label emptyLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("appt-detail");
        return l;
    }

    // ---------------------------------------------------
    // LOOKUPS
    // ---------------------------------------------------

    private Pet findPet(String petId) {
        for (Pet p : pets) if (p.petId().equalsIgnoreCase(petId)) return p;
        return null;
    }

    private GroomService findService(String code) {
        for (GroomService s : services) if (s.code().equalsIgnoreCase(code)) return s;
        return null;
    }

    private String ownerName(String ownerId) {
        for (Owner o : owners) if (o.ownerId().equalsIgnoreCase(ownerId)) return o.name();
        return ownerId;
    }

    private String sizeOf(String breedName) {
        for (Breed b : breeds) if (b.breed().equalsIgnoreCase(breedName)) return b.size();
        return "S";
    }

    private String stripeColour(String serviceCode) {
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