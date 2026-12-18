package com.group_finity.mascot.action;

import com.group_finity.mascot.Main;
import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.animation.Animation;
import com.group_finity.mascot.environment.Location;
import com.group_finity.mascot.script.VariableException;
import com.group_finity.mascot.script.VariableMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.locks.ReadWriteLock;

/**
 * Action for being dragged.
 *
 * @author Yuki Yamada
 * @author Shimeji-ee Group
 */
public class Dragged extends ActionBase {
    private static final Logger log = LoggerFactory.getLogger(Dragged.class);

    private static final String PARAMETER_OFFSETX = "OffsetX";
    private static final int DEFAULT_OFFSETX = 0;

    private static final String VARIABLE_FOOTX = "FootX";

    private static final String VARIABLE_FOOTDX = "FootDX";

    private static final String VARIABLE_SPINSPEED = "SpinSpeed";

    private double footX;

    private double footDx;

    private int timeToResist;

    private double scaling;

    private double swingAngle;

    private double swingVelocity;

    private double animationSpinSpeed;

    private int previousMouseX;

    private int previousMouseY;

    private double swingRadius;

    private int rotationCanvasSize;

    private long lastPhysicsNanos;

    private static final double PHYSICS_STEP = 0.01;

    private static final double GRAVITY = 1000;

    private static final double DAMPING = 0.38;

    private static final double SPIN_SPEED_SMOOTHING_SECONDS = 0.5;

    private static final double MOUSE_TURN_GAIN = 2.5;
    private static final double ROTATION_ANCHOR_OFFSET = 6;

    public Dragged(final String name, final ResourceBundle schema, final List<Animation> animations,
                   final VariableMap context) {
        super(name, schema, animations, context);
    }

    @Override
    public void init(final Mascot mascot) throws VariableException {
        super.init(mascot);

        scaling = Main.getInstance().getSettings().scaling;

        final Location cursor = getEnvironment().getCursor();
        final Point anchor = mascot.getAnchor();
        final double deltaX = anchor.x - cursor.getX();
        final double deltaY = anchor.y - cursor.getY();
        swingRadius = Math.max(50 * scaling, mascot.getImage().getSize().height * 0.4);
        rotationCanvasSize = getRotationCanvasSize(mascot.getImage().getImage());
        swingAngle = Math.atan2(deltaX, deltaY);
        swingVelocity = 0;
        animationSpinSpeed = 0;
        lastPhysicsNanos = System.nanoTime();
        previousMouseX = cursor.getX();
        previousMouseY = cursor.getY();
        mascot.beginDragMotion(new Point(cursor.getX(), cursor.getY()));
        footX = cursor.getX() + (int) Math.round(getOffsetX() * scaling);
        timeToResist = 250;
    }

    @Override
    public boolean hasNext() throws VariableException {
        return super.hasNext() && getTime() < timeToResist;
    }

    @Override
    protected void tick() throws VariableException {
        getMascot().setLookRight(false);
        getMascot().setDragging(true);
        getEnvironment().refreshWorkArea();

        final Location cursor = getEnvironment().getCursor();

        final Point anchor = getMascot().getAnchor();
        final long now = System.nanoTime();
        final double frameSeconds = Math.max(0.001, Math.min(0.08,
                (now - lastPhysicsNanos) / 1_000_000_000.0));
        lastPhysicsNanos = now;
        final int mouseDeltaX = cursor.getX() - previousMouseX;
        final int mouseDeltaY = cursor.getY() - previousMouseY;
        if (Math.abs(mouseDeltaX) >= 5 || Math.abs(mouseDeltaY) >= 5) {
            setTime(0);
        }

        previousMouseX = cursor.getX();
        previousMouseY = cursor.getY();

        final int newX = cursor.getX();

        /*
        By calculating footDx like this instead of simply setting it to newX - footX, we can make it oscillate between
        positive and negative values as it approaches 0. This is useful for mascot scripts that may use this variable
        in animation conditions to make the mascot sway back and forth when the cursor stops moving.
        */
        footDx = (footDx + (newX - footX) * 0.1) * 0.8;
        footX += footDx;

        // Put FootX and FootDX in the variables so they may be used in animation conditions
        putVariable(getSchema().getString(VARIABLE_FOOTDX), footDx);
        putVariable(getSchema().getString(VARIABLE_FOOTX), footX);

        // Apply the signed turn collected from native drag events, then let gravity and damping
        // shape the resulting pendulum motion between mouse movements.
        final double radius = swingRadius;
        final double gravity = GRAVITY * scaling;
        for (double elapsed = 0; elapsed < frameSeconds; elapsed += PHYSICS_STEP) {
            final double dt = Math.min(PHYSICS_STEP, frameSeconds - elapsed);
            final double angularAcceleration = -gravity * Math.sin(swingAngle) / radius;
            swingVelocity += angularAcceleration * dt;
            swingVelocity *= Math.exp(-DAMPING * dt);
            animationSpinSpeed += (Math.abs(swingVelocity) - animationSpinSpeed)
                    * (1 - Math.exp(-dt / SPIN_SPEED_SMOOTHING_SECONDS));
            swingAngle += swingVelocity * dt;
        }
        // Apply fresh mouse input after damping, so stronger drag damping does not blunt acceleration.
        swingVelocity -= getMascot().consumeDragTurn() * MOUSE_TURN_GAIN;
        swingAngle = Math.IEEEremainder(swingAngle, Math.PI * 2);

        putVariable(getSchema().getString(VARIABLE_SPINSPEED), animationSpinSpeed);
        getAnimation().apply(getMascot(), getTime());

        // Pin the head to the cursor and rotate the rest of the character around it.
        rotateImage(-swingAngle);
        anchor.setLocation(cursor.getX(), cursor.getY());

        // If the action's time is one less than timeToResist, there is a 90% chance that
        // we increase timeToResist by 1, which will make the next hasNext() call not return false.
        // This recreates the old lukewarm behavior while also keeping hasNext() deterministic.
        if (getTime() == timeToResist - 1 && Math.random() >= 0.1) {
            timeToResist++;
        }
    }

    private void rotateImage(final double angle) {
        final var mascot = getMascot();
        final var source = mascot.getImage();
        if (source == null) {
            return;
        }

        final BufferedImage image = source.getImage();
        final int width = image.getWidth();
        final int height = image.getHeight();
        final double pivotX = width / 2.0;
        final double pivotY = height * 0.30 + ROTATION_ANCHOR_OFFSET * scaling;
        rotationCanvasSize = Math.max(rotationCanvasSize, getRotationCanvasSize(image));
        final int canvasSize = rotationCanvasSize;
        final double canvasPivot = canvasSize / 2.0;
        final AffineTransform rotation = AffineTransform.getRotateInstance(angle, pivotX, pivotY);
        final AffineTransform placement = AffineTransform.getTranslateInstance(canvasPivot - pivotX,
                canvasPivot - pivotY);
        placement.concatenate(rotation);

        final BufferedImage rotated = new BufferedImage(canvasSize, canvasSize, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D graphics = rotated.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(image, placement, null);
        graphics.dispose();

        mascot.setImage(new com.group_finity.mascot.image.MascotImage(
                rotated, new Point((int) Math.round(canvasPivot), (int) Math.round(canvasPivot))));
    }

    private int getRotationCanvasSize(final BufferedImage image) {
        final double pivotX = image.getWidth() / 2.0;
        final double pivotY = image.getHeight() * 0.30 + ROTATION_ANCHOR_OFFSET * scaling;
        final double farthestCorner = Math.max(
                Math.max(Math.hypot(pivotX, pivotY), Math.hypot(image.getWidth() - pivotX, pivotY)),
                Math.max(Math.hypot(pivotX, image.getHeight() - pivotY),
                        Math.hypot(image.getWidth() - pivotX, image.getHeight() - pivotY)));
        final int size = (int) Math.ceil(farthestCorner * 2) + 4;
        return size % 2 == 0 ? size : size + 1;
    }

    @Override
    protected void refreshHotspots() {
        ReadWriteLock lock = getMascot().getHotspotLock();
        lock.writeLock().lock();
        try {
            // action does not support hotspots
            getMascot().clearHotspots();
        } finally {
            lock.writeLock().unlock();
        }
    }

    private int getOffsetX() throws VariableException {
        return eval(getSchema().getString(PARAMETER_OFFSETX), Number.class, DEFAULT_OFFSETX).intValue();
    }

}
