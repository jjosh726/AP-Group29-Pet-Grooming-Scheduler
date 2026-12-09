package my.edu.taylors.ap.ui.util;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

import java.util.Locale;

/**
 * A tiny front-facing pet drawn from JavaFX shapes (no image assets), tinted per breed.
 * Origin (0,0) is the ground point between the front paws; the pet is about 36 x 52 px.
 */
public final class PetSprite {

    public enum Ears { FLOPPY, POINTY, CAT }

    public record Look(Color fur, Color patch, Color ear, Ears ears) { }

    private static final Color DARK = Color.web("#2b2b33");

    public final Group root = new Group();
    public final Rotate headTilt = new Rotate(0, 0, -22);    // nod / tilt around the neck
    public final Rotate tailSwing = new Rotate(0, 8, -13);   // wag around the base of the tail
    public final Circle pupilL = new Circle(-5, -32, 1.7, DARK);
    public final Circle pupilR = new Circle(5, -32, 1.7, DARK);

    private final Group eyes = new Group();
    private final Group lids = new Group();
    private final Ellipse tongue = new Ellipse(0, -20.5, 2.2, 3.2);

    public PetSprite(Look look) {
        boolean cat = look.ears() == Ears.CAT;

        // tail (behind everything); both rotations share one pivot so they simply add up
        Ellipse tail = part(cat ? new Ellipse(17, -15, 9, 3) : new Ellipse(13.5, -14, 5.5, 3), look.fur());
        tail.getTransforms().addAll(new Rotate(cat ? -35 : 25, 8, -13), tailSwing);

        // body, chest and front paws
        Ellipse body = part(new Ellipse(0, -12, 13, 11), look.fur());
        Ellipse chest = new Ellipse(0, -10, 7, 8);
        chest.setFill(look.patch());
        Ellipse pawL = part(new Ellipse(-6, -2.5, 5, 3.2), look.patch());
        Ellipse pawR = part(new Ellipse(6, -2.5, 5, 3.2), look.patch());

        // head
        Group head = new Group();
        head.getTransforms().add(headTilt);
        if (look.ears() != Ears.FLOPPY) {
            head.getChildren().addAll(pointyEar(-1, look), pointyEar(1, look));   // behind the head
        }
        head.getChildren().add(part(new Circle(0, -30, 13), look.fur()));
        head.getChildren().add(part(new Ellipse(0, -27, 8.5, 9), look.patch()));
        if (look.ears() == Ears.FLOPPY) {
            head.getChildren().addAll(floppyEar(-1, look), floppyEar(1, look));   // over the cheeks
        }

        eyes.getChildren().addAll(
                new Circle(-5, -32, 3.2, Color.WHITE), new Circle(5, -32, 3.2, Color.WHITE),
                pupilL, pupilR);

        for (double x : new double[]{-5, 5}) {                                    // closed eyes for sleeping
            Arc lid = new Arc(x, -32, 3.2, 2.2, 200, 140);
            lid.setType(ArcType.OPEN);
            lid.setFill(null);
            lid.setStroke(DARK);
            lid.setStrokeWidth(1.2);
            lids.getChildren().add(lid);
        }
        lids.setVisible(false);

        tongue.setFill(Color.web("#ff8fa3"));
        tongue.setVisible(false);

        Ellipse nose = new Ellipse(0, -26.5, 2.6, 1.9);
        nose.setFill(cat ? Color.web("#ff9aa8") : DARK);

        head.getChildren().addAll(eyes, lids, tongue, nose);

        if (cat) {
            for (int side : new int[]{-1, 1}) {
                for (double dy : new double[]{-1.5, 1.5}) {
                    Line whisker = new Line(side * 7, -26 + dy, side * 17, -26 + dy * 2.2);
                    whisker.setStroke(Color.web("#b9b2a8"));
                    whisker.setStrokeWidth(0.7);
                    head.getChildren().add(whisker);
                }
            }
        }

        root.getChildren().addAll(tail, body, chest, pawL, pawR, head);
    }

    public void setAsleep(boolean asleep) {
        eyes.setVisible(!asleep);
        lids.setVisible(asleep);
    }

    public void setPanting(boolean panting) {
        tongue.setVisible(panting);
    }

    /** A looping blink every few seconds. The caller plays and stops it. */
    public Timeline blinking() {
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(eyes.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(2800), new KeyValue(eyes.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(2900), new KeyValue(eyes.scaleYProperty(), 0.1)),
                new KeyFrame(Duration.millis(3000), new KeyValue(eyes.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(3600), new KeyValue(eyes.scaleYProperty(), 1.0)));
        t.setCycleCount(Animation.INDEFINITE);
        return t;
    }

    // ---------------------------------------------------------------- drawing helpers

    private static <T extends Shape> T part(T shape, Color fill) {
        shape.setFill(fill);
        shape.setStroke(fill.deriveColor(0, 1, 0.78, 1));   // slightly darker outline
        shape.setStrokeWidth(0.8);
        return shape;
    }

    private static Polygon pointyEar(int side, Look look) {
        double tip = look.ears() == Ears.CAT ? -50 : -52;
        return part(new Polygon(side * 12, -36, side * 10, tip, side * 2, -42), look.ear());
    }

    private static Ellipse floppyEar(int side, Look look) {
        Ellipse ear = part(new Ellipse(side * 13, -28, 5, 10), look.ear());
        ear.setRotate(-side * 14);
        return ear;
    }

    // ---------------------------------------------------------------- breeds

    public static PetSprite forBreed(String breed) {
        String b = breed == null ? "" : breed.trim().toLowerCase(Locale.ROOT);
        Look look = switch (b) {
            case "shih tzu"           -> look("#e8d5b5", "#fff6e6", "#8b5a2b", Ears.FLOPPY);
            case "pomeranian"         -> look("#f2a65a", "#ffe2bd", "#f2a65a", Ears.POINTY);
            case "maltese"            -> look("#fbfbfb", "#ffffff", "#f1ede6", Ears.FLOPPY);
            case "toy poodle"         -> look("#c98b5a", "#e6b88f", "#b9774a", Ears.FLOPPY);
            case "persian cat"        -> look("#f4ece0", "#ffffff", "#f4ece0", Ears.CAT);
            case "beagle"             -> look("#c68642", "#ffffff", "#7a4a21", Ears.FLOPPY);
            case "corgi"              -> look("#e8943a", "#ffffff", "#e8943a", Ears.POINTY);
            case "cocker spaniel"     -> look("#a9622e", "#d9a066", "#7b3f1a", Ears.FLOPPY);
            case "border collie"      -> look("#2f3640", "#ffffff", "#2f3640", Ears.POINTY);
            case "golden retriever"   -> look("#e3b448", "#f4d98f", "#c8952a", Ears.FLOPPY);
            case "labrador retriever" -> look("#d8b878", "#ecd9ab", "#bd9b5a", Ears.FLOPPY);
            case "siberian husky"     -> look("#8f9aa6", "#ffffff", "#6e7884", Ears.POINTY);
            case "german shepherd"    -> look("#c08a47", "#6b4a2b", "#3b2a1a", Ears.POINTY);
            case "great dane"         -> look("#9aa7b8", "#dfe6ee", "#6f7b8c", Ears.FLOPPY);
            case "saint bernard"      -> look("#f7f3ec", "#c0733a", "#a85a2a", Ears.FLOPPY);
            case "newfoundland"       -> look("#2b2b33", "#4a4a55", "#1f1f26", Ears.FLOPPY);
            default                   -> look("#d9b38c", "#f3e2cc", "#b98d62", Ears.FLOPPY);
        };
        return new PetSprite(look);
    }

    private static Look look(String fur, String patch, String ear, Ears ears) {
        return new Look(Color.web(fur), Color.web(patch), Color.web(ear), ears);
    }
}