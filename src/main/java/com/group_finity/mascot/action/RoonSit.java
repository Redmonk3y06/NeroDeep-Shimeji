package com.group_finity.mascot.action;

import com.group_finity.mascot.Mascot;
import com.group_finity.mascot.animation.Animation;
import com.group_finity.mascot.environment.Area;
import com.group_finity.mascot.script.VariableException;
import com.group_finity.mascot.script.VariableMap;

import java.awt.Point;
import java.util.List;
import java.util.ResourceBundle;

/** Roon's chance to turn toward the center of his display when starting a sit. */
public class RoonSit extends Stay {
    public RoonSit(final String name, final ResourceBundle schema, final List<Animation> animations,
                   final VariableMap context) {
        super(name, schema, animations, context);
    }

    @Override
    public void init(final Mascot mascot) throws VariableException {
        super.init(mascot);
        if (mascot == null || Math.random() >= 0.7) {
            return;
        }

        Point anchor = mascot.getAnchor();
        Area screen = mascot.getEnvironment().getScreenAt(anchor);
        mascot.setLookRight(anchor.x < screen.getLeft() + screen.getWidth() / 2);
    }
}
