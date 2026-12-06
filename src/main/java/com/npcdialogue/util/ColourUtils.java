package com.npcdialogue.util;

import net.runelite.client.util.ColorUtil;

import java.awt.Color;

public final class ColourUtils {
    private ColourUtils() {}

    /**
     * Wrap text in a colour tag, leaving it untouched for the game's default (yellow) overhead colour
     * @param text Text to colour
     * @param color Colour to apply, null or yellow leaves the text as is
     * @return Text with a closed colour tag around it
     */
    public static String wrap(String text, Color color) {
        if (color == null || color.equals(Color.YELLOW) || text.isEmpty()) {
            return text;
        }

        return ColorUtil.wrapWithColorTag(text, color);
    }
}
