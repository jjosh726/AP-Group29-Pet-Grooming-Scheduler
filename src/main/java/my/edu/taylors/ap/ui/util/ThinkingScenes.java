package my.edu.taylors.ap.ui.util;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.value.WritableValue;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Small pet animations shown in the "waiting for the model" bubble. */
public final class ThinkingScenes {

    public static final double W = 300;
    public static final double H = 68;
    private static final double GROUND = 62;
    private static final double DOG_X = 110;
    private static final Random RNG = new Random();

    private ThinkingScenes() { }

    /** Fills the stage with the scene for {@code kind} (0-6), starts it and returns a stopper. */
    public static Runnable play(Pane stage, int kind) {
        stage.getChildren().clear();

        Line ground = new Line(0, GROUND, W, GROUND);
        ground.getStyleClass().add("thinking-ground");
        stage.getChildren().add(ground);

        List<Animation> anims = new ArrayList<>();
        switch (kind) {
            case 0 -> pawsAcross(stage, anims);
            case 1 -> beagleSniff(stage, anims);
            case 2 -> catAndYarn(stage, anims);
            case 3 -> goldenDigs(stage, anims);
            case 4 -> corgiZoomies(stage, anims);
            case 5 -> shihTzuNap(stage, anims);
            default -> huskyHowl(stage, anims);
        }
        anims.forEach(Animation::play);
        return () -> anims.forEach(Animation::stop);
    }

    // ---------------------------------------------------------------- 0: paws stepping left to right

    private static void pawsAcross(Pane stage, List<Animation> anims) {
        int[] step = {0};
        Timeline walker = new Timeline(new KeyFrame(Duration.millis(380), e -> {
            int i = step[0]++;
            double x = 14 + (i * 24) % 270;                                  // wraps back to the left edge
            double y = (i % 2 == 0) ? GROUND - 16 : GROUND - 36;              // left foot / right foot
            flash(stage, paw(x, y, 90, 1.0), 1500, 900);
        }));
        walker.setCycleCount(Animation.INDEFINITE);
        anims.add(walker);
    }

    // ---------------------------------------------------------------- 1: beagle on the scent

    private static void beagleSniff(Pane stage, List<Animation> anims) {
        PetSprite pet = PetSprite.forBreed("Beagle");
        Group mover = new Group(pet.root);
        mover.setLayoutY(GROUND);
        stage.getChildren().add(mover);

        patrol(mover, 5, anims);
        anims.add(pulse(pet.root.rotateProperty(), -5, 5, 210));               // waddle
        anims.add(pulse(pet.root.translateYProperty(), 0, -3, 105));           // little hops
        anims.add(pulse(pet.headTilt.angleProperty(), 0, 16, 280));            // nose to the ground
        anims.add(pulse(pet.tailSwing.angleProperty(), -18, 18, 130));
        anims.add(pet.blinking());

        Timeline prints = new Timeline(new KeyFrame(Duration.millis(420), e -> {
            double dir = mover.getScaleX() >= 0 ? 1 : -1;
            flash(stage, paw(mover.getTranslateX() - dir * 26, GROUND - 7, dir * 90, 0.65), 1400, 900);
        }));
        prints.setCycleCount(Animation.INDEFINITE);
        anims.add(prints);
    }

    // ---------------------------------------------------------------- 2: cat vs yarn

    private static void catAndYarn(Pane stage, List<Animation> anims) {
        PetSprite cat = PetSprite.forBreed("Persian Cat");
        cat.root.setLayoutX(120);
        cat.root.setLayoutY(GROUND);

        Circle ball = new Circle(0, 0, 7, Color.web("#ff9ec7"));
        ball.setStroke(Color.web("#e0709f"));
        Arc thread = new Arc(0, 0, 5, 5, 30, 140);
        thread.setType(ArcType.OPEN);
        thread.setFill(null);
        thread.setStroke(Color.WHITE);
        thread.setStrokeWidth(1.2);
        Group yarn = new Group(ball, thread);
        yarn.setLayoutY(GROUND - 7);
        stage.getChildren().addAll(cat.root, yarn);

        TranslateTransition roll = new TranslateTransition(Duration.seconds(1.8), yarn);
        roll.setFromX(190);
        roll.setToX(280);
        roll.setAutoReverse(true);
        roll.setCycleCount(Animation.INDEFINITE);
        roll.setInterpolator(Interpolator.EASE_BOTH);

        RotateTransition spin = new RotateTransition(Duration.seconds(1.8), yarn);
        spin.setFromAngle(0);
        spin.setToAngle(540);
        spin.setAutoReverse(true);
        spin.setCycleCount(Animation.INDEFINITE);
        spin.setInterpolator(Interpolator.EASE_BOTH);
        anims.add(roll);
        anims.add(spin);

        // the cat's pupils and head follow the ball
        DoubleBinding follow = yarn.translateXProperty().subtract(235).multiply(0.026);   // about -1.2 .. +1.2
        cat.pupilL.centerXProperty().bind(follow.add(-5));
        cat.pupilR.centerXProperty().bind(follow.add(5));
        cat.headTilt.angleProperty().bind(yarn.translateXProperty().subtract(235).multiply(0.15));

        anims.add(pulse(cat.tailSwing.angleProperty(), -28, 28, 650));
        anims.add(cat.blinking());
    }

    // ---------------------------------------------------------------- 3: golden digs up a bone

    private static void goldenDigs(Pane stage, List<Animation> anims) {
        PetSprite dog = PetSprite.forBreed("Golden Retriever");
        dog.root.setLayoutX(DOG_X);
        dog.root.setLayoutY(GROUND);
        dog.setPanting(true);

        Group bone = bone();
        bone.setLayoutX(200);
        bone.setLayoutY(GROUND - 6);
        bone.setOpacity(0);
        stage.getChildren().addAll(dog.root, bone);

        Timeline pop = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(bone.opacityProperty(), 0.0), new KeyValue(bone.translateYProperty(), 14.0)),
                new KeyFrame(Duration.millis(4000), new KeyValue(bone.opacityProperty(), 0.0), new KeyValue(bone.translateYProperty(), 14.0)),
                new KeyFrame(Duration.millis(4700), new KeyValue(bone.opacityProperty(), 1.0), new KeyValue(bone.translateYProperty(), -2.0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(6000), new KeyValue(bone.opacityProperty(), 1.0), new KeyValue(bone.translateYProperty(), -2.0)),
                new KeyFrame(Duration.millis(6300), new KeyValue(bone.opacityProperty(), 0.0), new KeyValue(bone.translateYProperty(), 14.0)));
        pop.setCycleCount(Animation.INDEFINITE);
        anims.add(pop);

        anims.add(pulse(dog.headTilt.angleProperty(), 0, 26, 170));            // head down, head up
        anims.add(pulse(dog.root.translateYProperty(), 0, 2, 170));
        anims.add(pulse(dog.tailSwing.angleProperty(), -22, 22, 150));
        anims.add(dog.blinking());

        Timeline digging = new Timeline(new KeyFrame(Duration.millis(150),
                e -> dirt(stage, DOG_X + (RNG.nextBoolean() ? 1 : -1) * (8 + RNG.nextInt(10)))));
        digging.setCycleCount(Animation.INDEFINITE);
        anims.add(digging);
    }

    private static void dirt(Pane stage, double x) {
        Circle d = new Circle(x, GROUND - 4, 1.8 + RNG.nextDouble(), Color.web("#8b5e3c"));
        double dx = Math.signum(x - DOG_X) * (10 + RNG.nextInt(12));

        Timeline arc = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(d.translateXProperty(), 0.0),
                        new KeyValue(d.translateYProperty(), 0.0), new KeyValue(d.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(220), new KeyValue(d.translateYProperty(), -18.0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(440), new KeyValue(d.translateXProperty(), dx),
                        new KeyValue(d.translateYProperty(), 2.0, Interpolator.EASE_IN),
                        new KeyValue(d.opacityProperty(), 0.0)));
        arc.setOnFinished(e -> stage.getChildren().remove(d));
        stage.getChildren().add(d);
        arc.play();
    }

    private static Group bone() {
        Color c = Color.web("#fdf6e3");
        Group g = new Group(new Rectangle(-9, -3, 18, 6));
        for (double x : new double[]{-9, 9}) {
            for (double y : new double[]{-3, 3}) {
                g.getChildren().add(new Circle(x, y, 3.6));
            }
        }
        for (Node n : g.getChildren()) {
            Shape s = (Shape) n;
            s.setFill(c);
            s.setStroke(Color.web("#d9ccb0"));
            s.setStrokeWidth(0.8);
        }
        g.setRotate(20);
        return g;
    }

    // ---------------------------------------------------------------- 4: corgi zoomies

    private static void corgiZoomies(Pane stage, List<Animation> anims) {
        PetSprite corgi = PetSprite.forBreed("Corgi");
        corgi.setPanting(true);
        Group mover = new Group(corgi.root);
        mover.setLayoutY(GROUND);
        stage.getChildren().add(mover);

        patrol(mover, 1.9, anims);
        anims.add(pulse(corgi.root.translateYProperty(), 0, -8, 120));         // big bounds
        anims.add(pulse(corgi.root.rotateProperty(), -7, 7, 160));
        anims.add(pulse(corgi.tailSwing.angleProperty(), -35, 35, 80));        // butt wiggle
        anims.add(corgi.blinking());

        Timeline streaks = new Timeline(new KeyFrame(Duration.millis(110), e -> {
            double dir = mover.getScaleX() >= 0 ? 1 : -1;
            double x = mover.getTranslateX() - dir * 24;
            double y = GROUND - 8 - RNG.nextInt(26);
            Line streak = new Line(x, y, x - dir * 14, y);
            streak.setStroke(Color.web("#b9c2e8"));
            streak.setStrokeWidth(1.6);
            streak.setStrokeLineCap(StrokeLineCap.ROUND);
            flash(stage, streak, 60, 260);
        }));
        streaks.setCycleCount(Animation.INDEFINITE);
        anims.add(streaks);
    }

    // ---------------------------------------------------------------- 5: shih tzu catnap

    private static void shihTzuNap(Pane stage, List<Animation> anims) {
        PetSprite pup = PetSprite.forBreed("Shih Tzu");
        pup.setAsleep(true);
        pup.root.setLayoutX(120);
        pup.root.setLayoutY(GROUND);
        stage.getChildren().add(pup.root);

        anims.add(pulse(pup.root.scaleYProperty(), 1.0, 1.05, 1100));          // slow breathing
        anims.add(pulse(pup.headTilt.angleProperty(), -8, -4, 1100));          // sleepy head droop
        anims.add(pulse(pup.tailSwing.angleProperty(), -4, 4, 1400));

        Timeline zs = new Timeline(new KeyFrame(Duration.millis(1000), e -> {
            Text z = new Text(146, GROUND - 40, "z");
            z.setFont(Font.font("System", FontWeight.BOLD, 13));
            z.setFill(Color.web("#7f8fcf"));

            TranslateTransition up = new TranslateTransition(Duration.millis(2200), z);
            up.setByX(22);
            up.setByY(-26);
            FadeTransition fade = new FadeTransition(Duration.millis(2200), z);
            fade.setFromValue(1);
            fade.setToValue(0);
            ScaleTransition grow = new ScaleTransition(Duration.millis(2200), z);
            grow.setFromX(0.8);
            grow.setFromY(0.8);
            grow.setToX(1.5);
            grow.setToY(1.5);

            ParallelTransition rise = new ParallelTransition(up, fade, grow);
            rise.setOnFinished(ev -> stage.getChildren().remove(z));
            stage.getChildren().add(z);
            rise.play();
        }));
        zs.setCycleCount(Animation.INDEFINITE);
        anims.add(zs);
    }

    // ---------------------------------------------------------------- 6: husky howls at the moon

    private static void huskyHowl(Pane stage, List<Animation> anims) {
        PetSprite husky = PetSprite.forBreed("Siberian Husky");
        husky.root.setLayoutX(DOG_X);
        husky.root.setLayoutY(GROUND);

        Circle moon = new Circle(250, 20, 10, Color.web("#fff3b0"));
        moon.setStroke(Color.web("#f0dc82"));

        Text howl = new Text(142, GROUND - 52, "Awoooo~");
        howl.setFont(Font.font("System", FontWeight.BOLD, 13));
        howl.setFill(Color.web("#6e7884"));
        howl.setOpacity(0);

        stage.getChildren().addAll(moon, husky.root, howl);

        Timeline sing = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(husky.headTilt.angleProperty(), 0.0),
                        new KeyValue(howl.opacityProperty(), 0.0)),
                new KeyFrame(Duration.millis(600), new KeyValue(husky.headTilt.angleProperty(), -24.0, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(900), new KeyValue(howl.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(2300), new KeyValue(husky.headTilt.angleProperty(), -24.0),
                        new KeyValue(howl.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(2800), new KeyValue(husky.headTilt.angleProperty(), 0.0, Interpolator.EASE_BOTH),
                        new KeyValue(howl.opacityProperty(), 0.0)),
                new KeyFrame(Duration.millis(3600), new KeyValue(husky.headTilt.angleProperty(), 0.0)));
        sing.setCycleCount(Animation.INDEFINITE);
        anims.add(sing);

        anims.add(pulse(husky.tailSwing.angleProperty(), -10, 10, 500));
        anims.add(husky.blinking());
    }

    // ---------------------------------------------------------------- helpers

    /** A paw print with its toes pointing up, then rotated to point the way it is walking. */
    private static Node paw(double x, double y, double angle, double scale) {
        Ellipse pad = new Ellipse(0, 4, 6.5, 5);
        Circle t1 = new Circle(-7, -3.5, 2.6);
        Circle t2 = new Circle(-2.6, -8, 2.6);
        Circle t3 = new Circle(2.6, -8, 2.6);
        Circle t4 = new Circle(7, -3.5, 2.6);
        for (Shape s : new Shape[]{pad, t1, t2, t3, t4}) {
            s.getStyleClass().add("paw-print");
        }
        Group g = new Group(pad, t1, t2, t3, t4);
        g.setTranslateX(x);
        g.setTranslateY(y);
        g.setRotate(angle);
        g.setScaleX(scale);
        g.setScaleY(scale);
        return g;
    }

    /** Adds a node, fades it in, holds, fades it out, then removes it from the stage. */
    private static void flash(Pane stage, Node n, double holdMs, double fadeOutMs) {
        n.setOpacity(0);
        stage.getChildren().add(n);

        FadeTransition in = new FadeTransition(Duration.millis(200), n);
        in.setToValue(1);
        FadeTransition out = new FadeTransition(Duration.millis(fadeOutMs), n);
        out.setDelay(Duration.millis(holdMs));
        out.setToValue(0);
        out.setOnFinished(e -> stage.getChildren().remove(n));
        new SequentialTransition(in, out).play();
    }

    /** Eases a property back and forth between two values forever. */
    private static Timeline pulse(WritableValue<Number> prop, double from, double to, double ms) {
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(prop, from)),
                new KeyFrame(Duration.millis(ms), new KeyValue(prop, to, Interpolator.EASE_BOTH)));
        t.setAutoReverse(true);
        t.setCycleCount(Animation.INDEFINITE);
        return t;
    }

    /** Walks a group across the stage and back, flipping scaleX to show which way it is going. */
    private static void patrol(Group mover, double secondsPerLength, List<Animation> anims) {
        mover.setScaleX(1);

        TranslateTransition right = new TranslateTransition(Duration.seconds(secondsPerLength), mover);
        right.setFromX(24);
        right.setToX(W - 24);
        right.setInterpolator(Interpolator.LINEAR);
        right.setOnFinished(e -> mover.setScaleX(-1));

        TranslateTransition left = new TranslateTransition(Duration.seconds(secondsPerLength), mover);
        left.setFromX(W - 24);
        left.setToX(24);
        left.setInterpolator(Interpolator.LINEAR);
        left.setOnFinished(e -> mover.setScaleX(1));

        SequentialTransition lap = new SequentialTransition(right, left);
        lap.setCycleCount(Animation.INDEFINITE);
        anims.add(lap);
    }
}