package my.edu.taylors.ap.ui.util;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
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

}
