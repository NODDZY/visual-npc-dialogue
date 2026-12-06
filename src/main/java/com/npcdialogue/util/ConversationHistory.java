package com.npcdialogue.util;

import com.npcdialogue.model.Dialogue;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines of the current conversation, with a cursor to step back and forward through them.
 * A conversation is everything said with one NPC. When a different NPC speaks, it starts afresh.
 */
public class ConversationHistory {
    static final int MAX_LINES = 50;

    private final List<Dialogue> lines = new ArrayList<>();
    private String speaker;
    private int cursor = -1;

    /**
     * Add a line as the latest, moving the cursor to it
     */
    public void record(Dialogue dialogue) {
        if (dialogue.getType() == Dialogue.Type.NPC) {
            if (speaker != null && !speaker.equals(dialogue.getName())) {
                lines.clear();
            }
            speaker = dialogue.getName();
        }

        lines.add(dialogue);
        if (lines.size() > MAX_LINES) {
            lines.remove(0);
        }
        cursor = lines.size() - 1;
    }

    /**
     * @return The line under the cursor, or null if there are none
     */
    public Dialogue current() {
        return cursor < 0 ? null : lines.get(cursor);
    }

    /**
     * Move back a line
     * @return The earlier line, or null if already at the first
     */
    public Dialogue previous() {
        return cursor <= 0 ? null : lines.get(--cursor);
    }

    /**
     * Move forward a line
     * @return The later line, or null if already at the latest
     */
    public Dialogue next() {
        return cursor < 0 || cursor >= lines.size() - 1 ? null : lines.get(++cursor);
    }

    public void clear() {
        lines.clear();
        speaker = null;
        cursor = -1;
    }
}
