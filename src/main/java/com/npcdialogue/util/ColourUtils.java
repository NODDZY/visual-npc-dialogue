package com.npcdialogue.util;

import net.runelite.client.util.ColorUtil;

import java.awt.Color;

public final class ColourUtils {
    private ColourUtils() {}

    /**
     * Wrap text in a colour tag, yellow is the game default so it is left as is
     * @param text Text to colour
     * @param color Colour to use, null or yellow leaves text as is
     * @return text wrapped in a colour tag
     */
    public static String wrap(String text, Color color) {
        if (color == null || color.equals(Color.YELLOW) || text.isEmpty()) {
            return text;
        }

        return ColorUtil.wrapWithColorTag(text, color);
    }
}
