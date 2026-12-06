package com.npcdialogue.model;

import org.junit.Test;

import java.awt.Color;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OverheadEffectTest {
    @Test
    public void noneHasNoColour() {
        assertNull(OverheadEffect.NONE.colourAt(0));
    }

    @Test
    public void flashAlternatesEveryTenCycles() {
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(0));
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(9));
        assertEquals(new Color(0xFFFF00), OverheadEffect.FLASH_1.colourAt(10));
        assertEquals(new Color(0xFF0000), OverheadEffect.FLASH_1.colourAt(20));
    }

    @Test
    public void glowBlendsBetweenPaletteColours() {
        assertEquals(new Color(0xFF0000), OverheadEffect.GLOW_1.colourAt(0));
        // 7/15 of the way through the first segment, red to yellow
        assertEquals(new Color(255, 119, 0), OverheadEffect.GLOW_1.colourAt(7));
        assertEquals(new Color(0xFFFF00), OverheadEffect.GLOW_1.colourAt(15));
    }

    @Test
    public void glowLoopsBackToTheStart() {
        assertEquals(new Color(0xFF0000), OverheadEffect.GLOW_1.colourAt(60));
    }
}
