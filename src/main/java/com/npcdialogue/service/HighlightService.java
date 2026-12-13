package com.npcdialogue.service;

import com.npcdialogue.DialogueConfig;
import com.npcdialogue.util.ColourUtils;
import com.npcdialogue.util.NameHighlighter;
import com.npcdialogue.util.NameHighlighter.Category;
import com.npcdialogue.util.NameHighlighter.Segment;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.Text;

import java.awt.Color;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Finds NPC and item names in dialogue using what the client already knows: the NPCs nearby and the items
 * in your inventory, equipment and bank. Names are only looked up when a line or chunk is shown, never per frame.
 */
@Singleton
public class HighlightService {
    @Inject private Client client;
    @Inject private ItemManager itemManager;
    @Inject private DialogueConfig config;

    // Item names per container, rebuilt only when that container changes
    private final Map<Integer, Set<String>> itemNames = new HashMap<>();

    /**
     * Refresh the item names held in a container, ignoring containers that are not tracked
     */
    public void refresh(int containerId, ItemContainer container) {
        if (containerId != InventoryID.INV && containerId != InventoryID.WORN && containerId != InventoryID.BANK) {
            return;
        }
        if (container == null) {
            itemNames.remove(containerId);
            return;
        }

        Set<String> names = new HashSet<>();
        for (Item item : container.getItems()) {
            if (item.getId() <= 0) {
                continue;
            }

            String name = itemManager.getItemComposition(itemManager.canonicalize(item.getId())).getName();
            if (name != null && !name.isEmpty() && !name.equals("null")) {
                names.add(name);
            }
        }
        itemNames.put(containerId, names);
    }

    public void clear() {
        itemNames.clear();
    }

    /**
     * Split text into plain and highlighted segments
     */
    public List<Segment> segments(String text) {
        Set<String> npcs = colourFor(Category.NPC) == null ? Collections.emptySet() : nearbyNpcNames();
        Set<String> items = colourFor(Category.ITEM) == null ? Collections.emptySet() : allItemNames();

        return NameHighlighter.segment(text, npcs, items, colourFor(Category.OTHER) != null);
    }

    /**
     * @return The colour set for a category, or null when it is left at the default so the normal text colour is used
     */
    public Color colourFor(Category category) {
        Color colour;
        switch (category) {
            case NPC:
                colour = config.highlightNpcColor();
                break;
            case ITEM:
                colour = config.highlightItemColor();
                break;
            default:
                colour = config.highlightOtherColor();
                break;
        }

        boolean unset = colour == null || (colour.getRGB() & 0xFFFFFF) == (DialogueConfig.HIGHLIGHT_UNSET.getRGB() & 0xFFFFFF);
        return unset ? null : colour;
    }

    /**
     * Colour text for the overhead, highlighting names. Each segment is wrapped on its own because a closing
     * colour tag resets to the default colour rather than restoring an outer one.
     * @param text Dialogue text, without colour tags
     * @param base Normal overhead colour, used for plain text and for names whose colour is unset
     */
    public String tag(String text, Color base) {
        StringBuilder tagged = new StringBuilder();

        for (Segment segment : segments(text)) {
            Color colour = segment.getCategory() == null ? null : colourFor(segment.getCategory());
            tagged.append(ColourUtils.wrap(segment.getText(), colour == null ? base : colour));
        }

        return tagged.toString();
    }

    private Set<String> nearbyNpcNames() {
        Set<String> names = new HashSet<>();

        for (NPC npc : client.getTopLevelWorldView().npcs()) {
            String name = npc.getName();
            if (npc.getId() != -1 && name != null) {
                names.add(Text.removeTags(name));
            }
        }

        return names;
    }

    private Set<String> allItemNames() {
        Set<String> names = new HashSet<>();
        itemNames.values().forEach(names::addAll);
        return names;
    }
}
