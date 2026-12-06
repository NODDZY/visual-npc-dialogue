package com.npcdialogue.util;

import com.npcdialogue.model.Dialogue;
import com.npcdialogue.model.Dialogue.Type;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ConversationHistoryTest {
    private static Dialogue npc(String name, String text) {
        return new Dialogue(name, text, Type.NPC);
    }

    private static Dialogue player(String text) {
        return new Dialogue("Me", text, Type.PLAYER);
    }

    @Test
    public void emptyHistoryHasNothingToShow() {
        ConversationHistory history = new ConversationHistory();
        assertNull(history.current());
        assertNull(history.previous());
        assertNull(history.next());
    }

    @Test
    public void cursorFollowsTheLatestLine() {
        ConversationHistory history = new ConversationHistory();
        history.record(npc("Aubury", "One"));
        history.record(player("Two"));
        assertEquals("Two", history.current().getText());
    }

    @Test
    public void stepsBackAndForward() {
        ConversationHistory history = new ConversationHistory();
        history.record(npc("Aubury", "One"));
        history.record(player("Two"));
        history.record(npc("Aubury", "Three"));

        assertEquals("Two", history.previous().getText());
        assertEquals("One", history.previous().getText());
        assertEquals("Two", history.next().getText());
        assertEquals("Three", history.next().getText());
    }

    @Test
    public void doesNothingAtEitherEnd() {
        ConversationHistory history = new ConversationHistory();
        history.record(npc("Aubury", "One"));
        history.record(npc("Aubury", "Two"));

        assertNull(history.next());
        assertEquals("Two", history.current().getText());

        history.previous();
        assertNull(history.previous());
        assertEquals("One", history.current().getText());
    }

    @Test
    public void newLineAfterSteppingBackMovesCursorToIt() {
        ConversationHistory history = new ConversationHistory();
        history.record(npc("Aubury", "One"));
        history.record(npc("Aubury", "Two"));
        history.previous();
        history.record(npc("Aubury", "Three"));
        assertEquals("Three", history.current().getText());
    }

    @Test
    public void differentNpcStartsANewConversation() {
        ConversationHistory history = new ConversationHistory();
        history.record(npc("Aubury", "One"));
        history.record(npc("Horacio", "Two"));
        assertNull(history.previous());
        assertEquals("Two", history.current().getText());
    }

    @Test
    public void playerLineBeforeTheFirstNpcLineIsKept() {
        ConversationHistory history = new ConversationHistory();
        history.record(player("Hello"));
        history.record(npc("Aubury", "Hi"));
        assertEquals("Hello", history.previous().getText());
    }

    @Test
    public void keepsOnlyTheLatestLines() {
        ConversationHistory history = new ConversationHistory();
        for (int i = 0; i < ConversationHistory.MAX_LINES + 5; i++) {
            history.record(npc("Aubury", "Line " + i));
        }

        int steps = 0;
        while (history.previous() != null) {
            steps++;
        }
        assertEquals(ConversationHistory.MAX_LINES - 1, steps);
        assertEquals("Line 5", history.current().getText());
    }
}
