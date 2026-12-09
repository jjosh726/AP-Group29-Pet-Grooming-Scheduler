package my.edu.taylors.ap.ui.util;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.value.WritableValue;
import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Puts a faint, gently animated mini pet behind the content of a card. */
public final class PetCardArt {

    private PetCardArt() { }

    /** Default look for the 300x200 My Pets card: top-right corner. */
    public static void attach(Pane card, String breed, String seed) {
        attach(card, breed, seed, 3.0, 0.20, 150, 200);
    }

    /**
     * @param scale   size multiplier (the sprite is about 36 x 52 px at 1.0)
     * @param opacity 0.2-0.35 reads as a watermark
     * @param right   distance from the card's right edge to the pet's centre
     * @param ground  y of the ground line between the pet's paws
     */
    public static void attach(Pane card, String breed, String seed,
                              double scale, double opacity, double right, double ground) {
        PetSprite pet = PetSprite.forBreed(breed);

        Group holder = new Group(pet.root);
        holder.getTransforms().add(new Scale(scale, scale));    // scales from the paws, so "ground" stays put
        holder.setOpacity(opacity);
        holder.setManaged(false);                               // doesn't affect the card's layout
        holder.setMouseTransparent(true);                       // clicks go to the card
        holder.layoutXProperty().bind(card.widthProperty().subtract(right));
        holder.setLayoutY(ground);
        card.getChildren().add(0, holder);                      // index 0 = behind the text

        List<Animation> anims = idle(pet, seed);

        // only run while the card is actually on screen, so removed cards don't keep animating
        card.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) anims.forEach(Animation::play);
            else anims.forEach(Animation::stop);
        });
        if (card.getScene() != null) anims.forEach(Animation::play);
    }

    // ---------------------------------------------------------------- idle loops

    private static List<Animation> idle(PetSprite pet, String seed) {
        Random rng = new Random(seed == null ? 0 : seed.hashCode());
        List<Animation> list = new ArrayList<>();

        // every pet: lazy tail wag + blink
        list.add(pulse(pet.tailSwing.angleProperty(), -14, 14, 700 + rng.nextInt(300), rng));
        Timeline blink = pet.blinking();
        blink.setDelay(Duration.millis(rng.nextInt(2000)));
        list.add(blink);

        // each pet gets one extra personality, picked from its id so it's stable between visits
        switch (Math.floorMod(seed == null ? 0 : seed.hashCode(), 3)) {
            case 0 -> list.add(pulse(pet.headTilt.angleProperty(), -7, 7, 1800, rng));        // curious head tilt
            case 1 -> list.add(pulse(pet.root.translateYProperty(), 0, -3, 650, rng));         // happy little bounce
            default -> list.add(pulse(pet.root.rotateProperty(), -3, 3, 1300, rng));          // sway
        }
        return list;
    }

    private static Timeline pulse(WritableValue<Number> prop, double from, double to, double ms, Random rng) {
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(prop, from)),
                new KeyFrame(Duration.millis(ms), new KeyValue(prop, to, Interpolator.EASE_BOTH)));
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        t.setDelay(Duration.millis(rng.nextInt(900)));         // desync the cards
        return t;
    }
}