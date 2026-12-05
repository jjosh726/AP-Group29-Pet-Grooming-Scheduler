package my.edu.taylors.ap.ui;

// such that content areas can also go to other pages
// for instance OwnerDashboard has a "view pets" button that should go to MyPets.fxml

public interface ChildNavigable {
    void setMainLayout(MainLayoutController mainLayout);
}
