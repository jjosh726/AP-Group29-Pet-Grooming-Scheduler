package my.edu.taylors.ap.ui.owner;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.mine.*;
import my.edu.taylors.ap.ui.ChildNavigable;
import my.edu.taylors.ap.ui.MainLayoutController;
import my.edu.taylors.ap.ui.Navigable;
import my.edu.taylors.ap.ui.Navigator;
import my.edu.taylors.ap.ui.util.Animations;
import my.edu.taylors.ap.ui.util.PetCardArt;
import my.edu.taylors.ap.ui.util.ServiceCardGenerator;
import my.edu.taylors.ap.scenario.mine.MyGroomingExceptions.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class BookAppointmentController implements Navigable, ChildNavigable {

    @FXML public DatePicker datePicker;
    @FXML public ComboBox hourComboBox;
    @FXML public ComboBox minuteComboBox;

    @FXML public HBox servicesSelectionContainer;
    @FXML public FlowPane petsSelectionContainer;
    @FXML public Label errorLabel;

    @FXML public Label basePriceValue;
    @FXML public Label discountValue;
    @FXML public Label surchargeValue;
    @FXML public Label totalPriceValue;
    @FXML public Label availabilityStatusLabel;

    // State containers
    @FXML public VBox bookingFormContainer;
    @FXML public VBox confirmationContainer;

    // Confirmation card labels
    @FXML public Region confirmedStripe;
    @FXML public Label confirmedServiceLabel;
    @FXML public Label confirmedPetLabel;
    @FXML public Label confirmedGroomerLabel;
    @FXML public Label confirmedTimeLabel;
    @FXML public Label confirmedDateLabel;
    @FXML public Label confirmedBasePriceValue;
    @FXML public Label confirmedDiscountValue;
    @FXML public Label confirmedSurchargeValue;
    @FXML public Label confirmedTotalValue;

    private Navigator navigator;
    private Appointment bookedAppointment;
    private Appointment rescheduling;

    private MainLayoutController mainLayout;

    List<Pet> myPets;
    List<Appointment> allAppointments;
    List<Breed> breeds;
    List<Groomer> groomers;
    List<GroomService> services;
    MyGroomingRules rules;

    String selectedPetId = null;
    String selectedServiceCode = null;
    String selectedGroomer = null;
    Estimate est;

    @Override
    public void setNavigator(Navigator navigator) {
        try {
            this.navigator = navigator;

            myPets = navigator.getSession().getMyPets();
            allAppointments = navigator.getSession().getAppointmentStore().findAll();
            breeds = navigator.getSession().getBreeds();
            groomers = navigator.getSession().getGroomers();
            services = navigator.getSession().getServices();
            rules = navigator.getSession().getRules();

            ServiceCardGenerator.loadServices(
                    servicesSelectionContainer,
                    navigator.getSession().getServices()
            );

            for (Node child: servicesSelectionContainer.getChildren()) {
                child.setOnMouseClicked(event -> {
                    selectedServiceCode = (String) child.getUserData();

                    for (Node card : servicesSelectionContainer.getChildren()) {
                        card.getStyleClass().remove("service-card-selected");
                    }

                    child.getStyleClass().add("service-card-selected");

                    handleCheckAvailability();
                });
            }

            loadPets();

            Appointment pending = navigator.getSession().takePendingReschedule();
            if (pending != null) startReschedule(pending);

            playFormAnimation();

        } catch (DataAccessException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getClass().getSimpleName() + ": " + e.getMessage());
            a.setHeaderText("Data could not be accessed.");
            a.showAndWait();
            Platform.exit();
            return;
        }
    }

    private Estimate calculateEstimate(String breedName, String serviceCode, boolean firstVisit) throws BreedNotFoundException, GroomServiceNotFoundException {

        // 1. Find breed size
        String size = null;

        for (Breed b : breeds) {
            if (b.breed().equalsIgnoreCase(breedName.trim())) {
                size = b.size();
            }
        }

        if (size == null) throw new BreedNotFoundException(breedName);


        // 2. Find GroomService
        GroomService service = null;

        for (GroomService s : services) {
            if (s.code().equalsIgnoreCase(serviceCode)) {
                service = s;
            }
        }

        if (service == null) throw new GroomServiceNotFoundException(serviceCode);


        // 3. Duration (rounded up to 15 mins)
        long tenthsOfMinutes = (long) service.baseMinutes() * rules.factorTenths(size);
        long blocks = tenthsOfMinutes / 150;
        if (tenthsOfMinutes % 150 != 0) blocks += 1;
        int minutes = (int) (blocks * 15);

        // 4. Surcharge & First-Visit Discount
        long surcharge = rules.surchargeSen(size);
        long discount = firstVisit
                ? Money.percentOf(service.basePriceSen(), rules.firstVisitPercent())
                : 0;

        long total = service.basePriceSen() + surcharge - discount;

        return new Estimate(
                service.code(),
                size,
                minutes,
                service.basePriceSen(),
                surcharge,
                discount,
                total
        );
    }

    @Override
    public void setMainLayout(MainLayoutController mainLayout) {
        this.mainLayout = mainLayout;
    }


    @FXML
    private void initialize() {
        // operating hours: 9:00 AM to 6:00 PM (last start hour 17)
        hourComboBox.setItems(FXCollections.observableArrayList(
                "09", "10", "11", "12", "13", "14", "15", "16", "17"
        ));

        // Multiples of 10 minutes
        minuteComboBox.setItems(FXCollections.observableArrayList(
                "00", "10", "20", "30", "40", "50"
        ));

        // defaults so the boxes aren't blank
        hourComboBox.setValue("10");
        minuteComboBox.setValue("00");

        // disable mondays
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (!empty && date != null && date.getDayOfWeek() == DayOfWeek.MONDAY) {
                    setDisable(true);
                }
            }
        });
    }

    @FXML
    public void handleGoToAgentPaw(ActionEvent actionEvent) {
        mainLayout.navigateTo("owner/AgentPawChat.fxml");
    }

    @FXML
    public boolean handleCheckAvailability() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        if (selectedPetId == null
                || selectedServiceCode == null
                || datePicker.getValue() == null
                || hourComboBox.getValue() == null
                || minuteComboBox.getValue() == null) {
            showError("Please select a pet, service, date, and time.");
            return false;
        }

        if (datePicker.getValue().getDayOfWeek() == DayOfWeek.MONDAY) {
            availabilityStatusLabel.setText("Unavailable: We are closed on Mondays. Operating hours are 9:00-18:00, Tuesday to Sunday.");
            return false;
        }

        try {
            selectedGroomer = null;
            Pet selectedPet = null;

            for (Pet p : myPets) {
                if (p.petId().equalsIgnoreCase(selectedPetId)) {
                    selectedPet = p;
                    break;
                }
            }

            if (selectedPet == null) throw new PetNotFoundException(selectedPetId);

            boolean isFirstVisit = firstVisitEligible(selectedPet);

            est = calculateEstimate(
                    selectedPet.breed(),
                    selectedServiceCode,
                    isFirstVisit
            );

            basePriceValue.setText(Money.rm(est.basePriceSen()));
            discountValue.setText("(" + Money.rm(est.discountSen()) + ")");
            surchargeValue.setText(Money.rm(est.surchargeSen()));
            totalPriceValue.setText(Money.rm(est.totalSen()));

            LocalDate selectedDate = datePicker.getValue();
            LocalTime startTime = getSelectedTime();
            LocalTime endTime = startTime.plusMinutes(est.minutes());

            if ("XL".equals(est.size()) && !startTime.equals(LocalTime.of(9, 0))) {
                availabilityStatusLabel.setText("Unavailable: XL dogs can only start at 09:00.");
                return false;
            }

            // check if session goes past closing time (18:00)
            if (endTime.isAfter(LocalTime.of(18, 0))) {
                availabilityStatusLabel.setText("Unavailable: Session ends at " + endTime + ", which is past closing time (18:00).");
                return false;
            }

            // check if this pet already has an overlapping appointment on the same date
            for (Appointment appt : allAppointments) {
                if (!appt.date().toString().equals(selectedDate.toString())) continue;
                if (rescheduling != null && appt.appointmentId().equalsIgnoreCase(rescheduling.appointmentId())) continue;

                LocalTime apptStart = LocalTime.parse(appt.start().toString());
                LocalTime apptEnd = LocalTime.parse(appt.end().toString());

                boolean overlaps = startTime.isBefore(apptEnd) && endTime.isAfter(apptStart);

                if (overlaps && appt.petId().equalsIgnoreCase(selectedPetId)) {
                    availabilityStatusLabel.setText("Unavailable: " + selectedPet.name() + " already has an appointment during this time.");
                    return false;
                }
            }

            // find an available groomer who can handle the pet's size
            int petSizeRank = sizeRank(est.size());

            for (Groomer groomer : groomers) {
                if (sizeRank(groomer.maxSize()) < petSizeRank) {
                    continue;
                }

                boolean groomerBusy = false;

                for (Appointment appt : allAppointments) {
                    if (!appt.date().toString().equals(selectedDate.toString())) continue;
                    if (!appt.groomer().equalsIgnoreCase(groomer.name())) continue;
                    if (rescheduling != null && appt.appointmentId().equalsIgnoreCase(rescheduling.appointmentId())) continue;

                    LocalTime apptStart = LocalTime.parse(appt.start().toString());
                    LocalTime apptEnd = LocalTime.parse(appt.end().toString());

                    if (startTime.isBefore(apptEnd) && endTime.isAfter(apptStart)) {
                        groomerBusy = true;
                        break;
                    }
                }

                if (!groomerBusy) {
                    selectedGroomer = groomer.name();
                    break;
                }
            }

            // update label and return result
            if (selectedGroomer != null) {
                availabilityStatusLabel.setText(
                        "Available: Groomer " + selectedGroomer + " is free from " + startTime + " to " + endTime + "."
                );
                return true;
            } else {
                availabilityStatusLabel.setText(
                        "Unavailable: No groomers available for size " + est.size() + " from " + startTime + " to " + endTime + "."
                );
                return false;
            }

        } catch (Exception e) {
            showError(e.getMessage());
            return false;
        }
    }

    private int sizeRank(String size) {
        if (size == null) return 0;
        return switch (size.trim().toUpperCase()) {
            case "S" -> 1;
            case "M" -> 2;
            case "L" -> 3;
            case "XL" -> 4;
            default -> 0;
        };
    }

    public void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    @FXML
    public void handleBookAppointment(ActionEvent actionEvent) {
        if (!handleCheckAvailability()) {
            return;
        }

        try {
            // Refresh appointments list in case anything changed
            allAppointments = navigator.getSession().getAppointmentStore().findAll();

            Pet selectedPet = null;
            for (Pet p : myPets) {
                if (p.petId().equalsIgnoreCase(selectedPetId)) {
                    selectedPet = p;
                    break;
                }
            }
            if (selectedPet == null) throw new PetNotFoundException(selectedPetId);

            GroomService selectedService = null;
            for (GroomService s : services) {
                if (s.code().equalsIgnoreCase(selectedServiceCode)) {
                    selectedService = s;
                    break;
                }
            }
            if (selectedService == null) throw new GroomServiceNotFoundException(selectedServiceCode);

            boolean isFirstVisit = firstVisitEligible(selectedPet);
            Estimate est = calculateEstimate(selectedPet.breed(), selectedServiceCode, isFirstVisit);

            LocalDate date = datePicker.getValue();
            LocalTime startTime = getSelectedTime();
            LocalTime endTime = startTime.plusMinutes(est.minutes());

            // Use navigator.getSession().getOwnerId() (or selectedPet.ownerId() depending on your Session getter)
            String ownerId = navigator.getSession().getCurrentOwner().ownerId();

            String id = rescheduling != null ? rescheduling.appointmentId() : nextAppointmentId();

            Appointment newAppointment = new Appointment(
                    id, selectedPet.petId(), est.serviceCode(), selectedGroomer,
                    date.toString(), startTime.toString(), endTime.toString(),
                    est.totalSen(), ownerId
            );

            var store = navigator.getSession().getAppointmentStore();

            if (rescheduling != null) {
                List<Appointment> all = store.findAll();
                all.replaceAll(a -> a.appointmentId().equalsIgnoreCase(id) ? newAppointment : a);
                store.saveAll(all);
                allAppointments.replaceAll(a -> a.appointmentId().equalsIgnoreCase(id) ? newAppointment : a);
                rescheduling = null;
            } else {
                store.append(newAppointment);
                allAppointments.add(newAppointment);
            }
            bookedAppointment = newAppointment;

            // Populate confirmation card details
            confirmedServiceLabel.setText(selectedService.name());
            confirmedPetLabel.setText(selectedPet.name() + " (" + selectedPet.petId() + ")");
            confirmedGroomerLabel.setText(selectedGroomer);
            confirmedTimeLabel.setText(startTime + " - " + endTime);
            confirmedDateLabel.setText(date.toString());

            confirmedBasePriceValue.setText(Money.rm(est.basePriceSen()));
            confirmedDiscountValue.setText("(" + Money.rm(est.discountSen()) + ")");
            confirmedSurchargeValue.setText(Money.rm(est.surchargeSen()));
            confirmedTotalValue.setText(Money.rm(est.totalSen()));

            // Update stripe color class if your CSS uses appt-stripe-bath, appt-stripe-full, etc.
            confirmedStripe.getStyleClass().removeIf(c -> c.startsWith("appt-stripe-"));
            confirmedStripe.getStyleClass().add("appt-stripe-" + selectedService.code().toLowerCase());

            // Switch from State 1 (Form) to State 2 (Confirmed)
            bookingFormContainer.setVisible(false);
            bookingFormContainer.setManaged(false);
            confirmationContainer.setVisible(true);
            confirmationContainer.setManaged(true);

            playConfirmationAnimation();

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private LocalTime getSelectedTime() {
        String hour = hourComboBox.getValue().toString();
        String minute = minuteComboBox.getValue().toString();

        if (hour == null || minute == null) {
            return null;
        }

        return LocalTime.of(
                Integer.parseInt(hour),
                Integer.parseInt(minute)
        );
    }

    private void loadPets() {
        petsSelectionContainer.getChildren().clear();

        for (Pet pet : myPets) {
            Label petIdLabel = new Label(pet.petId());
            petIdLabel.getStyleClass().add("booking-pet-id");

            Label petNameLabel = new Label(pet.name());
            petNameLabel.getStyleClass().add("booking-pet-name");

            Label petBreedLabel = new Label(pet.breed());
            petBreedLabel.getStyleClass().add("booking-pet-breed");

            for (Breed breed : breeds) {
                if (breed.breed().equalsIgnoreCase(pet.breed())) {
                    petBreedLabel.setText(petBreedLabel.getText() + " (" + breed.size() + ")");
                }
            }

            Label petVisitsLabel = new Label(
                    firstVisitEligible(pet) ? "* First Visit Discount Available" : ""
            );
            petVisitsLabel.setWrapText(true);
            petVisitsLabel.setTranslateY(20);
            petVisitsLabel.getStyleClass().add("booking-pet-breed");

            VBox petCard = new VBox(10,
                    petIdLabel,
                    new VBox(
                            petNameLabel,
                            petBreedLabel,
                            petVisitsLabel
                    )
            );
            petCard.getStyleClass().add("booking-pet-card");
            petCard.setPrefWidth(142);
            petCard.setPrefHeight(150);

            PetCardArt.attach(petCard, pet.breed(), pet.petId(), 0.85, 0.25, 26, 150);

            petCard.setOnMouseClicked(event -> {
                selectedPetId = pet.petId();

                for (Node child : petsSelectionContainer.getChildren()) {
                    child.getStyleClass().remove("booking-pet-card-selected");
                }

                petCard.getStyleClass().add("booking-pet-card-selected");

                handleCheckAvailability();
            });

            petCard.setUserData(pet.petId());
            if (pet.petId().equals(selectedPetId)) {
                petCard.getStyleClass().add("booking-pet-card-selected");
            }

            petsSelectionContainer.getChildren().add(petCard);
        }
    }

    private boolean hasUpcomingAppointment(String petId) {
        LocalDate today = LocalDate.now();
        for (Appointment a : allAppointments) {
            if (!a.petId().equalsIgnoreCase(petId)) continue;
            // when rescheduling, the appointment being moved doesn't count against the pet
            if (rescheduling != null && a.appointmentId().equalsIgnoreCase(rescheduling.appointmentId())) continue;
            if (!LocalDate.parse(a.date()).isBefore(today)) return true;
        }
        return false;
    }

    private boolean firstVisitEligible(Pet pet) {
        return pet.visits() == 0 && !hasUpcomingAppointment(pet.petId());
    }

    // size()+1 would produce duplicate ids once appointments can be deleted
    private String nextAppointmentId() {
        int max = 0;
        for (Appointment a : allAppointments) {
            try {
                max = Math.max(max, Integer.parseInt(a.appointmentId().substring(3)));
            } catch (RuntimeException ignored) { }
        }
        return String.format("GR-%04d", max + 1);
    }

    @FXML
    public void handleCancelConfirmed(ActionEvent actionEvent) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel this appointment?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(b -> b == ButtonType.YES).isEmpty()) return;

        try {
            var store = navigator.getSession().getAppointmentStore();
            List<Appointment> all = store.findAll();
            all.removeIf(a -> a.appointmentId().equalsIgnoreCase(bookedAppointment.appointmentId()));
            store.saveAll(all);

            allAppointments.removeIf(a -> a.appointmentId().equalsIgnoreCase(bookedAppointment.appointmentId()));
            bookedAppointment = null;
            mainLayout.navigateTo("owner/MyAppointments.fxml");
        } catch (DataAccessException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    public void handleRescheduleConfirmed(ActionEvent actionEvent) {
        startReschedule(bookedAppointment);
        playFormAnimation();
    }

    private void startReschedule(Appointment appt) {
        rescheduling = appt;
        selectedPetId = appt.petId();
        selectedServiceCode = appt.serviceCode();
        selectedGroomer = null;

        loadPets();

        for (Node card : servicesSelectionContainer.getChildren()) {
            card.getStyleClass().remove("service-card-selected");
            if (appt.serviceCode().equalsIgnoreCase((String) card.getUserData())) {
                card.getStyleClass().add("service-card-selected");
            }
        }

        // only date and time can change
        petsSelectionContainer.setDisable(true);
        servicesSelectionContainer.setDisable(true);

        datePicker.setValue(LocalDate.parse(appt.date()));
        LocalTime start = LocalTime.parse(appt.start());
        hourComboBox.setValue(String.format("%02d", start.getHour()));
        minuteComboBox.setValue(String.format("%02d", start.getMinute()));

        confirmationContainer.setVisible(false);
        confirmationContainer.setManaged(false);
        bookingFormContainer.setVisible(true);
        bookingFormContainer.setManaged(true);

        handleCheckAvailability();
    }

    // ---------------------------------------------------
    // ANIMATIONS
    // ---------------------------------------------------

    // booking form: each section of the form, then the pet and service cards inside it
    private void playFormAnimation() {
        List<Node> sections = new ArrayList<>(bookingFormContainer.getChildren());
        Animations.playStaggeredEntrance(sections, 380, 90, 18);

        List<Node> cards = new ArrayList<>();
        cards.addAll(petsSelectionContainer.getChildren());
        cards.addAll(servicesSelectionContainer.getChildren());
        Animations.playStaggeredEntrance(cards, 320, 50, 10);
    }

    // confirmation state: the heading/card/buttons stagger in
    private void playConfirmationAnimation() {
        List<Node> items = new ArrayList<>(confirmationContainer.getChildren());
        Animations.playStaggeredEntrance(items, 380, 100, 18);
    }
}
