package com.npcdialogue.model;

import java.awt.Color;

/**
 * Approximations of the RuneScape chat colour effects, driven by tinting the overhead text each client tick.
 * The client API cannot set the real effects, only the text.
 */
public enum OverheadEffect {
    NONE("None", false),
    SOLID_CUSTOM("Solid (your colour)", false, true, true),
    FLASH_CUSTOM("Flash (your two colours)", false, true, false),
    GLOW_CUSTOM("Glow (your two colours)", true, true, false),
    FLASH_1("Flash 1 (red / yellow)", false, 0xFF0000, 0xFFFF00),
    FLASH_2("Flash 2 (cyan / blue)", false, 0x00FFFF, 0x0000FF),
    FLASH_3("Flash 3 (dark green / green)", false, 0x008000, 0x00FF00),
    GLOW_1("Glow 1 (red, yellow, green, cyan)", true, 0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF),
    GLOW_2("Glow 2 (red, magenta, blue, cyan)", true, 0xFF0000, 0xFF00FF, 0x0000FF, 0x00FFFF),
    GLOW_3("Glow 3 (white, green, cyan)", true, 0xFFFFFF, 0x00FF00, 0x00FFFF);

    // Client ticks (20ms) each flash colour is held for, which is half a second
    static final int FLASH_CYCLES = 25;
    // Client ticks taken to blend from one glow colour to the next, which is 0.8 seconds
    static final int GLOW_CYCLES = 40;

    private final String displayName;
    private final boolean smooth;
    private final boolean custom;
    private final boolean solid;
    private final Color[] palette;

    OverheadEffect(String displayName, boolean smooth, int... palette) {
        this.displayName = displayName;
        this.smooth = smooth;
        this.custom = false;
        this.solid = false;
        this.palette = new Color[palette.length];
        for (int i = 0; i < palette.length; i++) {
            this.palette[i] = new Color(palette[i]);
        }
    }

    /**
     * An effect using colours chosen in the settings
     * @param solid Whether it stays on the first colour rather than moving to the second
     */
    OverheadEffect(String displayName, boolean smooth, boolean custom, boolean solid) {
        this.displayName = displayName;
        this.smooth = smooth;
        this.custom = custom;
        this.solid = solid;
        this.palette = new Color[0];
    }

    /**
     * @param elapsedCycles Client ticks since the chunk was shown
     * @return Colour to tint the text with, or null when there is no effect or it needs the chosen colours of {@link #colourAt(int, Color, Color)}
     */
    public Color colourAt(int elapsedCycles) {
        return pick(palette, smooth, elapsedCycles);
    }

    /**
     * @param elapsedCycles Client ticks since the chunk was shown
     * @param first First colour chosen in the settings, used by the "your colour" effects
     * @param second Second colour chosen in the settings, which they flash or glow to
     * @return Colour to tint the text with, or null when there is no effect
     */
    public Color colourAt(int elapsedCycles, Color first, Color second) {
        if (!custom) {
            return colourAt(elapsedCycles);
        }

        Color start = first == null ? Color.WHITE : first;
        Color end = second == null ? start : second;
        return pick(solid ? new Color[] { start } : new Color[] { start, end }, smooth, elapsedCycles);
    }

    private static Color pick(Color[] palette, boolean smooth, int elapsedCycles) {
        if (palette.length == 0) {
            return null;
        }

        if (!smooth) {
            return palette[(elapsedCycles / FLASH_CYCLES) % palette.length];
        }

        int segment = (elapsedCycles / GLOW_CYCLES) % palette.length;
        float blend = (elapsedCycles % GLOW_CYCLES) / (float) GLOW_CYCLES;
        Color from = palette[segment];
        Color to = palette[(segment + 1) % palette.length];

        return new Color(
            lerp(from.getRed(), to.getRed(), blend),
            lerp(from.getGreen(), to.getGreen(), blend),
            lerp(from.getBlue(), to.getBlue(), blend)
        );
    }

    private static int lerp(int from, int to, float blend) {
        return Math.round(from + (to - from) * blend);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
