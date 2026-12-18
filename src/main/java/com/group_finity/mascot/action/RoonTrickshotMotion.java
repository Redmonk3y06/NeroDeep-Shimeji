package com.group_finity.mascot.action;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.animation.Animation;
import com.group_finity.mascot.animation.Pose;
import com.group_finity.mascot.image.ImagePairs;
import com.group_finity.mascot.image.MascotImage;
import com.group_finity.mascot.script.VariableException;
import com.group_finity.mascot.script.VariableMap;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ThreadLocalRandom;

/** Roon's impact, cursor flight, catch, and orbit before his normal fall. */
public class RoonTrickshotMotion extends ActionBase {
    private static final int IMPACT_TICKS = 4;
    private static final int CATCH_TICKS = 6;
    private static final int SPIN_RAMP_TICKS = 12;
    private static final int MAX_FLIGHT_TICKS = 125;
    private static final double START_SPIN_SPEED = 2 * Math.PI / 18;
    private static final double FULL_SPIN_SPEED = 2 * Math.PI / 12;
    private static final double FLIGHT_ART_ANGLE = -3 * Math.PI / 4;

    private int phase;
    private int phaseTick;
    private int spinCount;
    private double spinAngle;
    private double scaling;

    public RoonTrickshotMotion(final String name, final ResourceBundle schema,
                              final List<Animation> animations, final VariableMap context) {
        super(name, schema, animations, context);
    }

    @Override
    public void init(final Mascot mascot) throws VariableException {
        super.init(mascot);
        phase = 0;
        phaseTick = 0;
        spinCount = ThreadLocalRandom.current().nextInt(1, 6);
        spinAngle = 0;
        scaling = Main.getInstance().getSettings().scaling;
    }

    @Override
    public boolean hasNext() throws VariableException {
        return phase < 4 && super.hasNext();
    }

    @Override
    protected void tick() throws LostGroundException {
        final Mascot mascot = getMascot();
        final Point anchor = mascot.getAnchor();
        final Point cursor = new Point(getEnvironment().getCursor().getX(),
                getEnvironment().getCursor().getY());

        switch (phase) {
            case 0 -> {
                pose(0).apply(mascot);
                if (++phaseTick >= IMPACT_TICKS) advance();
            }
            case 1 -> {
                final double dx = cursor.x - anchor.x;
                final double dy = cursor.y - anchor.y;
                final double distance = Math.hypot(dx, dy);
                final double speed = Math.min(50 * scaling,
                        Math.max(16 * scaling, distance * 0.18));
                final BufferedImage flight = source(1);
                // The outstretched hand reaches the leading corner of the flight sprite.
                final double leeway = Math.hypot(flight.getWidth() / 2.0, flight.getHeight() / 2.0);
                if (distance <= leeway + speed) {
                    anchor.setLocation(cursor);
                    advance();
                    showCatch();
                } else if (phaseTick >= MAX_FLIGHT_TICKS) {
                    throw new LostGroundException("Roon could not catch the mouse");
                } else {
                    anchor.setLocation(anchor.x + (int) Math.round(dx * speed / distance),
                            anchor.y + (int) Math.round(dy * speed / distance));
                    showRotated(1, Math.atan2(dy, dx) - FLIGHT_ART_ANGLE,
                            flight.getWidth() / 2.0, flight.getHeight() / 2.0);
                    phaseTick++;
                }
            }
            case 2 -> {
                anchor.setLocation(cursor);
                showCatch();
                if (++phaseTick >= CATCH_TICKS) advance();
            }
            case 3 -> {
                anchor.setLocation(cursor);
                final Point grabPoint = ImagePairs.get(pose(3).imageKey()).getImage(false).getCenter();
                showRotated(3, spinAngle, grabPoint.x, grabPoint.y);
                final double ramp = Math.min(1.0, phaseTick / (double) SPIN_RAMP_TICKS);
                spinAngle += START_SPIN_SPEED + (FULL_SPIN_SPEED - START_SPIN_SPEED) * ramp;
                phaseTick++;
                if (spinAngle >= 2 * Math.PI * spinCount) advance();
            }
            default -> { }
        }
    }

    private void showCatch() {
        final Point grabPoint = ImagePairs.get(pose(2).imageKey()).getImage(false).getCenter();
        showRotated(2, 0, grabPoint.x, grabPoint.y);
    }

    private Pose pose(final int index) {
        return getAnimations().get(index).getPoseAt(0);
    }

    private BufferedImage source(final int index) {
        return ImagePairs.get(pose(index).imageKey()).getImage(false).getImage();
    }

    private void showRotated(final int index, final double angle,
                             final double pivotX, final double pivotY) {
        final BufferedImage image = source(index);
        final int size = (int) Math.ceil(2 * Math.max(
                Math.max(Math.hypot(pivotX, pivotY), Math.hypot(image.getWidth() - pivotX, pivotY)),
                Math.max(Math.hypot(pivotX, image.getHeight() - pivotY),
                        Math.hypot(image.getWidth() - pivotX, image.getHeight() - pivotY)))) + 4;
        final int center = (size + 1) / 2;
        final BufferedImage rotated = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = rotated.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        final AffineTransform placement = AffineTransform.getTranslateInstance(center - pivotX,
                center - pivotY);
        placement.rotate(angle, pivotX, pivotY);
        graphics.drawImage(image, placement, null);
        graphics.dispose();
        getMascot().setImage(new MascotImage(rotated, new Point(center, center)));
    }

    private void advance() {
        phase++;
        phaseTick = 0;
    }
}
