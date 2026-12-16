package my.edu.taylors.ap.ui.util;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.util.Duration;

import java.util.List;

public class Animations {
    /**
     * Fades each node from 0 -> 1 opacity while floating upward by offsetY pixels,
     * staggered sequentially by staggerMs.
     */
     public static void playStaggeredEntrance(List<Node> nodes, double durationMs, double staggerMs, double offsetY) {
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);

            // Set starting state immediately so there is no 1-frame flicker
            node.setOpacity(0);
            node.setTranslateY(offsetY);

            FadeTransition fade = new FadeTransition(Duration.millis(durationMs), node);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slide = new TranslateTransition(Duration.millis(durationMs), node);
            slide.setFromY(offsetY);
            slide.setToY(0.0);
            slide.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition anim = new ParallelTransition(fade, slide);
            anim.setDelay(Duration.millis(i * staggerMs));
            anim.play();
        }
    }

    public static void fadeIn(Node node, double durationMs) {
        node.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(durationMs), node);
        fade.setToValue(1.0);
        fade.setInterpolator(Interpolator.EASE_OUT);
        fade.play();
    }

    /** Gently bobs a node up and down forever. Call stop() on the result when done. */
    public static Animation startBobbing(Node node, double offsetY, double halfPeriodMs) {
        TranslateTransition bob = new TranslateTransition(Duration.millis(halfPeriodMs), node);
        bob.setFromY(0);
        bob.setToY(offsetY);
        bob.setAutoReverse(true);
        bob.setCycleCount(Animation.INDEFINITE);
        bob.setInterpolator(Interpolator.EASE_BOTH);
        bob.play();
        return bob;
    }

    /** Quick squish, overshoot and settle. Good for button clicks. */
    public static void clickBounce(Node node) {
        stopPrevious(node, "clickBounce");
        node.setScaleX(1);
        node.setScaleY(1);

        Timeline bounce = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(node.scaleXProperty(), 1.0),
                        new KeyValue(node.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(90),
                        new KeyValue(node.scaleXProperty(), 0.93, Interpolator.EASE_OUT),
                        new KeyValue(node.scaleYProperty(), 0.93, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(210),
                        new KeyValue(node.scaleXProperty(), 1.04, Interpolator.EASE_BOTH),
                        new KeyValue(node.scaleYProperty(), 1.04, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(320),
                        new KeyValue(node.scaleXProperty(), 1.0, Interpolator.EASE_BOTH),
                        new KeyValue(node.scaleYProperty(), 1.0, Interpolator.EASE_BOTH)));
        node.getProperties().put("clickBounce", bounce);
        bounce.play();
    }

    /** Icon grows a little and wiggles side to side, then settles. */
    public static void iconWiggle(Node icon) {
        if (icon == null) return;
        stopPrevious(icon, "iconWiggle");
        icon.setRotate(0);
        icon.setScaleX(1);
        icon.setScaleY(1);

        Timeline wiggle = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(icon.rotateProperty(), 0),
                        new KeyValue(icon.scaleXProperty(), 1.0),
                        new KeyValue(icon.scaleYProperty(), 1.0)),
                new KeyFrame(Duration.millis(90),
                        new KeyValue(icon.rotateProperty(), -16, Interpolator.EASE_BOTH),
                        new KeyValue(icon.scaleXProperty(), 1.25, Interpolator.EASE_OUT),
                        new KeyValue(icon.scaleYProperty(), 1.25, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(190),
                        new KeyValue(icon.rotateProperty(), 12, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(280),
                        new KeyValue(icon.rotateProperty(), -6, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(380),
                        new KeyValue(icon.rotateProperty(), 0, Interpolator.EASE_BOTH),
                        new KeyValue(icon.scaleXProperty(), 1.0, Interpolator.EASE_BOTH),
                        new KeyValue(icon.scaleYProperty(), 1.0, Interpolator.EASE_BOTH)));
        icon.getProperties().put("iconWiggle", wiggle);
        wiggle.play();
    }

    // if the user clicks quickly, stop the old animation so the two don't fight
    private static void stopPrevious(Node node, String key) {
        Object old = node.getProperties().get(key);
        if (old instanceof Animation a) {
            a.stop();
        }
    }
}
