package com.npcdialogue.model;

import org.junit.Test;

import java.awt.Color;

import static com.npcdialogue.model.OverheadEffect.FLASH_CYCLES;
import static com.npcdialogue.model.OverheadEffect.GLOW_CYCLES;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OverheadEffectTest {
    @Test
    public void noneHasNoColour() {
        assertNull(OverheadEffect.NONE.colourAt(0));
    }

    @Test
    public void flashAlternatesEveryFlashPeriod() {
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(0));
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(FLASH_CYCLES - 1));
        assertEquals(new Color(0xFFFF00), OverheadEffect.FLASH_1.colourAt(FLASH_CYCLES));
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(FLASH_CYCLES * 2));
    }

    @Test
    public void glowBlendsBetweenPaletteColours() {
        assertEquals(new Color(0xFF0000), OverheadEffect.GLOW_1.colourAt(0));
        // Halfway through the first segment, red to yellow
        assertEquals(new Color(255, 128, 0), OverheadEffect.GLOW_1.colourAt(GLOW_CYCLES / 2));
        assertEquals(new Color(0xFFFF00), OverheadEffect.GLOW_1.colourAt(GLOW_CYCLES));
    }

    @Test
    public void glowLoopsBackToTheStart() {
        // GLOW_1 has four colours
        assertEquals(new Color(0xFF0000), OverheadEffect.GLOW_1.colourAt(GLOW_CYCLES * 4));
    }

    @Test
    public void effectsAreSlowEnoughToSee() {
        // 50 client ticks make a second: a colour should hold for a good fraction of one, and a fade for most of one
        assertTrue(FLASH_CYCLES >= 20);
        assertTrue(GLOW_CYCLES >= 30);
    }

    @Test
    public void customFlashAlternatesBetweenYourTwoColours() {
        Color blue = new Color(0x0000FF);
        Color lightBlue = new Color(0x6699FF);
        assertEquals(blue, OverheadEffect.FLASH_CUSTOM.colourAt(0, blue, lightBlue));
        assertEquals(lightBlue, OverheadEffect.FLASH_CUSTOM.colourAt(FLASH_CYCLES, blue, lightBlue));
        assertEquals(blue, OverheadEffect.FLASH_CUSTOM.colourAt(FLASH_CYCLES * 2, blue, lightBlue));
    }

    @Test
    public void customGlowFadesBetweenYourTwoColoursAndLoops() {
        Color from = new Color(0, 0, 0);
        Color to = new Color(150, 150, 150);
        assertEquals(from, OverheadEffect.GLOW_CUSTOM.colourAt(0, from, to));
        assertEquals(new Color(75, 75, 75), OverheadEffect.GLOW_CUSTOM.colourAt(GLOW_CYCLES / 2, from, to));
        assertEquals(to, OverheadEffect.GLOW_CUSTOM.colourAt(GLOW_CYCLES, from, to));
        assertEquals(from, OverheadEffect.GLOW_CUSTOM.colourAt(GLOW_CYCLES * 2, from, to));
    }

    @Test
    public void solidStaysOnYourFirstColour() {
        Color blue = new Color(0x0000FF);
        assertEquals(blue, OverheadEffect.SOLID_CUSTOM.colourAt(0, blue, Color.WHITE));
        assertEquals(blue, OverheadEffect.SOLID_CUSTOM.colourAt(37, blue, Color.WHITE));
        assertEquals(blue, OverheadEffect.SOLID_CUSTOM.colourAt(500, blue, Color.WHITE));
    }

    @Test
    public void customEffectsHaveNoColourWithoutOne() {
        assertNull(OverheadEffect.FLASH_CUSTOM.colourAt(0));
    }

    @Test
    public void fixedEffectsIgnoreTheCustomColour() {
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(0, Color.BLUE, Color.YELLOW));
        assertNull(OverheadEffect.NONE.colourAt(0, Color.BLUE, Color.YELLOW));
    }
}
