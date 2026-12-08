package my.edu.taylors.ap.ui.util;

// creates the service cards for owner dashboard and prices/services

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.mine.GroomService;

import java.util.List;

public class ServiceCardGenerator {

    public static void loadServices(HBox servicesContainer, List<GroomService> services) {
        servicesContainer.getChildren().clear();

        for (GroomService service : services) {
            // service code
            Label serviceCodeLabel = new Label(service.code());
            serviceCodeLabel.getStyleClass().add("service-code");

            // service name
            Label serviceNameLabel = new Label(service.name());
            serviceNameLabel.getStyleClass().add("service-name");
            serviceNameLabel.setWrapText(true);

            // reusable grow regions
            Region vGrowRegion = new Region();
            VBox.setVgrow(vGrowRegion, Priority.ALWAYS);

            // service card
            VBox serviceCard = new VBox(
                    new VBox(serviceCodeLabel, serviceNameLabel),
                    vGrowRegion,
                    new VBox(4,
                            createDetailRow("Base Minutes", Integer.toString(service.baseMinutes())),
                            createDetailRow("Base Price", Money.rm(service.basePriceSen()))
                    )
            );
            serviceCard.setPrefWidth(230);
            serviceCard.setPrefHeight(200);
            HBox.setHgrow(serviceCard, Priority.ALWAYS);
            serviceCard.getStyleClass().add("service-card");
            serviceCard.setUserData(service.code());

            servicesContainer.getChildren().add(serviceCard);
        }
    }

    private static HBox createDetailRow(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("service-detail-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("service-detail-value");

        return new HBox(titleLabel, spacer, valueLabel);
    }
}
