package com.npcdialogue.model;

import java.awt.Color;

/**
 * Approximations of the RuneScape chat colour effects, driven by tinting the overhead text each client tick.
 * The client API cannot set the real effects, only the text.
 */
public enum OverheadEffect {
    NONE("None", false),
    FLASH_1("Flash 1 (red / yellow)", false, 0xFF0000, 0xFFFF00),
    FLASH_2("Flash 2 (cyan / blue)", false, 0x00FFFF, 0x0000FF),
    FLASH_3("Flash 3 (dark green / green)", false, 0x008000, 0x00FF00),
    GLOW_1("Glow 1 (red, yellow, green, cyan)", true, 0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF),
    GLOW_2("Glow 2 (red, magenta, blue, cyan)", true, 0xFF0000, 0xFF00FF, 0x0000FF, 0x00FFFF),
    GLOW_3("Glow 3 (white, green, cyan)", true, 0xFFFFFF, 0x00FF00, 0x00FFFF);

    // Client ticks (20ms) each flash colour is held for
    static final int FLASH_CYCLES = 10;
    // Client ticks taken to blend from one glow colour to the next
    static final int GLOW_CYCLES = 15;

    private final String displayName;
    private final boolean smooth;
    private final int[] palette;

    OverheadEffect(String displayName, boolean smooth, int... palette) {
        this.displayName = displayName;
        this.smooth = smooth;
        this.palette = palette;
    }

    /**
     * @param elapsedCycles Client ticks since the chunk was shown
     * @return Colour to tint the text with, or null when there is no effect
     */
    public Color colourAt(int elapsedCycles) {
        if (palette.length == 0) {
            return null;
        }

        if (!smooth) {
            return new Color(palette[(elapsedCycles / FLASH_CYCLES) % palette.length]);
        }

        int segment = (elapsedCycles / GLOW_CYCLES) % palette.length;
        float blend = (elapsedCycles % GLOW_CYCLES) / (float) GLOW_CYCLES;
        Color from = new Color(palette[segment]);
        Color to = new Color(palette[(segment + 1) % palette.length]);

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
