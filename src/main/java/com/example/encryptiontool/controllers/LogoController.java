package com.example.encryptiontool.controllers;

import javafx.animation.*;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.*;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class LogoController implements Initializable {

    @FXML private Canvas logoCanvas;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        drawLogo(0);
        // Subtle rotation/pulse animation
        Timeline tl = new Timeline(
            new KeyFrame(Duration.ZERO, e -> {}),
            new KeyFrame(Duration.seconds(3), e -> {})
        );
        // Animate a shine effect
        double[] angle = {0};
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                angle[0] += 0.015;
                drawLogo(angle[0]);
            }
        };
        timer.start();
    }

    private void drawLogo(double animAngle) {
        GraphicsContext gc = logoCanvas.getGraphicsContext2D();
        double w = logoCanvas.getWidth();
        double h = logoCanvas.getHeight();
        gc.clearRect(0, 0, w, h);

        double cx = w / 2;
        double cy = h / 2;
        double r = Math.min(w, h) / 2 - 4;

        // Outer glow
        RadialGradient glow = new RadialGradient(0, 0, cx, cy, r + 6, false, CycleMethod.NO_CYCLE,
            new Stop(0.6, Color.rgb(100, 180, 255, 0.18)),
            new Stop(1.0, Color.TRANSPARENT));
        gc.setFill(glow);
        gc.fillOval(cx - r - 6, cy - r - 6, (r + 6) * 2, (r + 6) * 2);

        // Outer ring
        gc.setStroke(Color.rgb(80, 160, 240, 0.7));
        gc.setLineWidth(2.5);
        gc.strokeOval(cx - r, cy - r, r * 2, r * 2);

        // Background circle
        RadialGradient bg = new RadialGradient(0, 0, cx - r * 0.3, cy - r * 0.3, r * 1.2, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(30, 50, 90)),
            new Stop(0.6, Color.rgb(15, 28, 58)),
            new Stop(1.0, Color.rgb(8, 15, 35)));
        gc.setFill(bg);
        gc.fillOval(cx - r, cy - r, r * 2, r * 2);

        // Inner decorative ring
        gc.setStroke(Color.rgb(60, 120, 200, 0.4));
        gc.setLineWidth(1);
        double ir = r * 0.88;
        gc.strokeOval(cx - ir, cy - ir, ir * 2, ir * 2);

        // Animated arc (rotating highlight)
        gc.save();
        gc.translate(cx, cy);
        gc.rotate(Math.toDegrees(animAngle));
        gc.translate(-cx, -cy);
        gc.setStroke(Color.rgb(120, 200, 255, 0.35));
        gc.setLineWidth(3);
        gc.strokeArc(cx - r + 2, cy - r + 2, (r - 2) * 2, (r - 2) * 2, 30, 60, javafx.scene.shape.ArcType.OPEN);
        gc.restore();

        // Shield body
        double shieldW = r * 0.82;
        double shieldH = r * 0.88;
        double sx = cx - shieldW / 2;
        double sy = cy - shieldH / 2 - 2;
        drawShield(gc, sx, sy, shieldW, shieldH);

        // Lock shackle (top arc)
        double lockW = r * 0.28;
        double lockH = r * 0.28;
        double lockX = cx - lockW / 2;
        double lockY = cy - lockH * 0.9;
        gc.setStroke(Color.rgb(255, 220, 80));
        gc.setLineWidth(3.5);
        gc.strokeArc(lockX, lockY - lockH * 0.4, lockW, lockH, 0, 180, javafx.scene.shape.ArcType.OPEN);

        // Lock body
        double lbW = r * 0.36;
        double lbH = r * 0.28;
        double lbX = cx - lbW / 2;
        double lbY = cy - 2;
        RadialGradient lockGrad = new RadialGradient(0, 0, lbX + lbW / 2, lbY + lbH / 4, lbW * 0.7, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(255, 230, 100)),
            new Stop(1.0, Color.rgb(200, 140, 20)));
        gc.setFill(lockGrad);
        gc.fillRoundRect(lbX, lbY, lbW, lbH, 6, 6);
        gc.setStroke(Color.rgb(160, 100, 10));
        gc.setLineWidth(1.2);
        gc.strokeRoundRect(lbX, lbY, lbW, lbH, 6, 6);

        // Keyhole
        gc.setFill(Color.rgb(15, 28, 58));
        double khR = lbH * 0.22;
        gc.fillOval(cx - khR, lbY + lbH * 0.18, khR * 2, khR * 2);
        gc.fillRect(cx - khR * 0.5, lbY + lbH * 0.42, khR, lbH * 0.38);

        // Small orbit dots
        for (int i = 0; i < 6; i++) {
            double dotAngle = animAngle * 0.5 + i * Math.PI / 3;
            double dotR = r * 0.94;
            double dx = cx + dotR * Math.cos(dotAngle);
            double dy = cy + dotR * Math.sin(dotAngle);
            double dotSize = (i % 2 == 0) ? 3.5 : 2.2;
            gc.setFill(Color.rgb(100, 180, 255, i % 2 == 0 ? 0.9 : 0.5));
            gc.fillOval(dx - dotSize / 2, dy - dotSize / 2, dotSize, dotSize);
        }
    }

    private void drawShield(GraphicsContext gc, double x, double y, double w, double h) {
        // Shield shape using bezier curves
        gc.save();
        gc.beginPath();
        double cx = x + w / 2;
        gc.moveTo(cx, y);
        gc.lineTo(x + w, y + h * 0.25);
        gc.lineTo(x + w, y + h * 0.6);
        gc.bezierCurveTo(x + w, y + h * 0.85, cx + w * 0.15, y + h * 0.95, cx, y + h);
        gc.bezierCurveTo(cx - w * 0.15, y + h * 0.95, x, y + h * 0.85, x, y + h * 0.6);
        gc.lineTo(x, y + h * 0.25);
        gc.closePath();

        LinearGradient shieldFill = new LinearGradient(0, y, 0, y + h, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.rgb(25, 60, 130, 0.55)),
            new Stop(1, Color.rgb(10, 30, 80, 0.35)));
        gc.setFill(shieldFill);
        gc.fill();

        gc.setStroke(Color.rgb(80, 160, 255, 0.7));
        gc.setLineWidth(1.8);
        gc.stroke();
        gc.restore();
    }
}
