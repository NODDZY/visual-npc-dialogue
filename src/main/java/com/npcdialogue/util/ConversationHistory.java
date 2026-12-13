package com.npcdialogue.util;

import com.npcdialogue.model.Dialogue;

import java.util.ArrayList;
import java.util.List;

/**
 * Lines of the current conversation, with a cursor to step through them
 * A different NPC speaking starts a new conversation
 */
public class ConversationHistory {
    static final int MAX_LINES = 50;

    private final List<Dialogue> lines = new ArrayList<>();
    private String speaker;
    private int cursor = -1;

    /**
     * Add a line and move the cursor to it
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
     * @return line at the cursor, null if there are none
     */
    public Dialogue current() {
        return cursor < 0 ? null : lines.get(cursor);
    }

    /**
     * Move the cursor back
     * @return earlier line, null if already at the first
     */
    public Dialogue previous() {
        return cursor <= 0 ? null : lines.get(--cursor);
    }

    /**
     * Move the cursor forward
     * @return later line, null if already at the latest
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
