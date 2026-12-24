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

/** Roon's impact, cursor flight, and orbit before his normal fall. */
public class RoonTrickshotMotion extends ActionBase {
    private static final int IMPACT_TICKS = 4;
    private static final int SPIN_RAMP_TICKS = 12;
    private static final int MAX_FLIGHT_TICKS = 125;
    private static final double START_SPIN_SPEED = 2 * Math.PI / 18;
    private static final double FULL_SPIN_SPEED = 2 * Math.PI / 12;
    private static final double FLIGHT_ART_ANGLE = -3 * Math.PI / 4;
    private static final double FLIGHT_SPEED_FACTOR = 0.18;

    private int phase;
    private int phaseTick;
    private int spinCount;
    private double approachAngle;
    private double spinTravel;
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
        approachAngle = -Math.PI / 2;
        spinTravel = 0;
        scaling = Main.getInstance().getSettings().scaling;
    }

    @Override
    public boolean hasNext() throws VariableException {
        return phase < 3 && super.hasNext();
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
                if (dx != 0) mascot.setLookRight(dx > 0);
                if (distance != 0) approachAngle = Math.atan2(dy, dx);
                final double speed = flightSpeed(distance);
                final BufferedImage flight = facingImage(pose(1)).getImage();
                // The outstretched hand reaches the leading corner of the flight sprite.
                final double leeway = Math.hypot(flight.getWidth() / 2.0, flight.getHeight() / 2.0);
                if (distance <= leeway + speed) {
                    advance();
                    spin(cursor);
                } else if (phaseTick >= MAX_FLIGHT_TICKS) {
                    throw new LostGroundException("Roon could not catch the mouse");
                } else {
                    anchor.setLocation(anchor.x + (int) Math.round(dx * speed / distance),
                            anchor.y + (int) Math.round(dy * speed / distance));
                    final double artAngle = mascot.isLookRight() ? -Math.PI - FLIGHT_ART_ANGLE : FLIGHT_ART_ANGLE;
                    final int size = canvasSize(flight, spinSprite());
                    final int center = (size + 1) / 2;
                    final double remaining = anchor.distance(cursor);
                    // Move the window with the reaching hand. Once the next step can catch the
                    // cursor, keep the window there so the sprite swap needs no move or resize.
                    final Point viewport = remaining <= leeway + flightSpeed(remaining)
                            ? cursor
                            : new Point(anchor.x + (int) Math.round(leeway * Math.cos(approachAngle)),
                                    anchor.y + (int) Math.round(leeway * Math.sin(approachAngle)));
                    final Point imageAnchor = new Point(center + anchor.x - viewport.x,
                            center + anchor.y - viewport.y);
                    showRotated(flight, approachAngle - artAngle, flight.getWidth() / 2.0,
                            flight.getHeight() / 2.0, size, imageAnchor);
                    phaseTick++;
                }
            }
            case 2 -> spin(cursor);
            default -> { }
        }
    }

    private void spin(final Point cursor) {
        final Mascot mascot = getMascot();
        mascot.getAnchor().setLocation(cursor);
        final MascotImage sprite = spinSprite();
        final Point pivot = sprite.getCenter();
        // The sprite hangs below its grip. Start with the grip leading along the approach,
        // then swing right counterclockwise or left clockwise in screen coordinates.
        final double angle = approachAngle + Math.PI / 2 + (mascot.isLookRight() ? -spinTravel : spinTravel);
        final int size = canvasSize(facingImage(pose(1)).getImage(), sprite);
        final int center = (size + 1) / 2;
        showRotated(sprite.getImage(), angle, pivot.x, pivot.y, size, new Point(center, center));

        final double ramp = Math.min(1.0, phaseTick / (double) SPIN_RAMP_TICKS);
        spinTravel += START_SPIN_SPEED + (FULL_SPIN_SPEED - START_SPIN_SPEED) * ramp;
        phaseTick++;
        if (spinTravel >= 2 * Math.PI * spinCount) advance();
    }

    private Pose pose(final int index) {
        return getAnimations().get(index).getPoseAt(0);
    }

    private MascotImage facingImage(final Pose pose) {
        return ImagePairs.get(pose.imageKey()).getImage(getMascot().isLookRight() != pose.reverseImage());
    }

    private MascotImage spinSprite() {
        return facingImage(getAnimations().getLast().getPoseAt(0));
    }

    private double flightSpeed(final double distance) {
        return Math.min(50 * scaling, Math.max(16 * scaling, distance * FLIGHT_SPEED_FACTOR));
    }

    private int canvasSize(final BufferedImage flight, final MascotImage spin) {
        final double reach = Math.hypot(flight.getWidth() / 2.0, flight.getHeight() / 2.0);
        // Bound the distance at which distance <= reach + flightSpeed(distance) can hold.
        final double catchDistance = Math.max(reach + flightSpeed(0), reach / (1 - FLIGHT_SPEED_FACTOR));
        final Point grip = spin.getCenter();
        final BufferedImage image = spin.getImage();
        final double spinRadius = Math.hypot(Math.max(grip.x, image.getWidth() - grip.x),
                Math.max(grip.y, image.getHeight() - grip.y));
        return (int) Math.ceil(2 * Math.max(reach + catchDistance, spinRadius)) + 4;
    }

    private void showRotated(final BufferedImage image, final double angle,
                             final double pivotX, final double pivotY, final int size,
                             final Point imageAnchor) {
        final BufferedImage rotated = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = rotated.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        final AffineTransform placement = AffineTransform.getTranslateInstance(imageAnchor.x - pivotX,
                imageAnchor.y - pivotY);
        placement.rotate(angle, pivotX, pivotY);
        graphics.drawImage(image, placement, null);
        graphics.dispose();
        getMascot().setImage(new MascotImage(rotated, imageAnchor));
    }

    private void advance() {
        phase++;
        phaseTick = 0;
    }
}
