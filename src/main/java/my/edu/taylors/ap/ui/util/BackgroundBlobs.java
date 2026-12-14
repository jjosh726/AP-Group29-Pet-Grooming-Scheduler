package my.edu.taylors.ap.ui.util;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.WritableValue;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BackgroundBlobs extends Pane {

    /** fx, fy = position as a fraction of the window
     *  size = radius as a fraction of the window.
     *  moveX, moveY = how far (px) it drifts.
     *  */

    private record Spec(double fx, double fy, double size, Color owner, Color groomer,
                        double moveX, double moveY) { }

    private static final Spec[] SPECS = {
            new Spec(0.10, 0.05, 0.30, Color.web("#e9e4fc"), Color.web("#fdf0cd"), 120, 90),
            new Spec(0.02, 0.55, 0.30, Color.web("#96a8fa"), Color.web("#fad6a0"), 100, 140),
            new Spec(0.95, 0.05, 0.32, Color.web("#f6caf0"), Color.web("#fce2be"), 140, 100),
            new Spec(0.98, 0.60, 0.28, Color.web("#c4bcfa"), Color.web("#f7c4b0"), 110, 130),
            new Spec(0.08, 1.00, 0.32, Color.web("#fbbee2"), Color.web("#f6b0a6"), 130, 100),
            new Spec(0.95, 1.00, 0.30, Color.web("#ecc4f4"), Color.web("#f5beaa"), 120, 110)
    };

    private final List<Circle> blobs = new ArrayList<>();
    private boolean groomerTheme = false;

    public BackgroundBlobs() {
        setMouseTransparent(true);
        setPickOnBounds(false);

        // keep the drifting blobs inside the window
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);

        Random random = new Random(7);
        for (Spec spec : SPECS) {
            Circle blob = new Circle();
            blob.layoutXProperty().bind(widthProperty().multiply(spec.fx()));
            blob.layoutYProperty().bind(heightProperty().multiply(spec.fy()));
            blob.radiusProperty().bind(widthProperty().add(heightProperty()).multiply(spec.size() / 2));
            blob.setFill(gradient(spec.owner()));
            getChildren().add(blob);
            blobs.add(blob);

            // each property loops on its own time, so the shape keeps changing
            loop(blob.translateXProperty(), -spec.moveX(), spec.moveX(), random);
            loop(blob.translateYProperty(), -spec.moveY(), spec.moveY(), random);
            loop(blob.scaleXProperty(), 0.85, 1.2, random);
            loop(blob.scaleYProperty(), 0.85, 1.2, random);
        }
    }

    /** Puts this layer at the very back of the given root pane. */
    public void attachTo(Pane root) {
        root.getChildren().add(0, this);
        setManaged(false);
        root.widthProperty().addListener((o, oldW, w) -> resize(w.doubleValue(), root.getHeight()));
        root.heightProperty().addListener((o, oldH, h) -> resize(root.getWidth(), h.doubleValue()));
        resize(root.getWidth(), root.getHeight());
    }

    /** Switch the colours between the owner and groomer themes. */
    public void setGroomerTheme(boolean groomer) {
        this.groomerTheme = groomer;
        for (int i = 0; i < blobs.size(); i++) {
            Spec spec = SPECS[i];
            blobs.get(i).setFill(gradient(groomer ? spec.groomer() : spec.owner()));
        }
    }

    private static RadialGradient gradient(Color c) {
        return new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, c.deriveColor(0, 1, 1, 0.75)),
                new Stop(0.55, c.deriveColor(0, 1, 1, 0.30)),
                new Stop(1.0, c.deriveColor(0, 1, 1, 0.0)));
    }

    private static void loop(WritableValue<Number> property, double from, double to, Random random) {
        double seconds = 1 + random.nextDouble() * 1;          // 9 to 18 seconds
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(property, from, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.seconds(seconds), new KeyValue(property, to, Interpolator.EASE_BOTH)));
        timeline.setAutoReverse(true);
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.jumpTo(Duration.seconds(random.nextDouble() * seconds));   // start at different points
        timeline.play();
    }
}