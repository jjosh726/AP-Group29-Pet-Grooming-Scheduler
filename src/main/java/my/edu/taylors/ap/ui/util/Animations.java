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
}
