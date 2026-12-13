package com.npcdialogue.service;

import com.npcdialogue.DialogueConfig;
import com.npcdialogue.model.Chunk;
import com.npcdialogue.model.Dialogue;
import com.npcdialogue.util.ChunkUtils;
import com.npcdialogue.util.ColourUtils;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.inject.Inject;

@Slf4j
public class OverheadService {
    // Player-paced chunks never time out, so the game's own overhead timer is kept topped up with this
    private static final int HOLD_CYCLES = 100;

    private static class Playback {
        private final Actor actor;
        private final Color color;
        private final List<Chunk> chunks;
        private final boolean replay;
        private boolean paced;
        private int index;
        private String chunk;
        private String body;
        private boolean inGap;
        private boolean rendered;
        private Color shownColor;
        private int elapsedCycles;
        private int remainingCycles;

        private Playback(Actor actor, Color color, List<Chunk> chunks, boolean replay, boolean paced) {
            this.actor = actor;
            this.color = color;
            this.chunks = chunks;
            this.replay = replay;
            this.paced = paced;
        }

        private boolean hasMore() {
            return index < chunks.size() - 1;
        }
    }

    @Inject private Client client;
    @Inject private DialogueConfig config;
    @Inject private HighlightService highlightService;

    private final List<Playback> active = new ArrayList<>();

    /**
     * @param replay Whether this is a replay of an earlier line, which never holds up the dialogue
     */
    public void setOverheadTextNpc(Actor npc, Dialogue dialogue, boolean replay) {
        play(npc, dialogue, config.npcOverheadColor(), replay);
        log.debug("Set overhead dialogue for {} to: {}", npc.getName(), dialogue.getText());
    }

    /**
     * @param replay Whether this is a replay of an earlier line, which never holds up the dialogue
     */
    public void setOverheadTextPlayer(Dialogue dialogue, boolean replay) {
        play(client.getLocalPlayer(), dialogue, config.playerOverheadColor(), replay);
        log.debug("Set overhead dialogue for player to: {}", dialogue.getText());
    }

    /**
     * Advances chunk playback, called once per client tick (20ms)
     */
    public void onClientTick() {
        active.removeIf(playback -> !tick(playback));
    }

    /**
     * Whether any overhead chunks of live dialogue are still waiting to be shown
     */
    public boolean hasUpcomingChunks() {
        return active.stream().anyMatch(playback -> !playback.replay && (playback.inGap || playback.hasMore()));
    }

    /**
     * Show the next chunk straight away
     * @return false if there is none, because nothing is playing or it is on its last chunk
     */
    public boolean advance() {
        Playback playback = current();
        if (playback == null || !(playback.inGap || playback.hasMore())) {
            return false;
        }

        showChunk(playback, playback.index + 1);
        return true;
    }

    /**
     * Show the chunk before the one being shown
     * @return false if there is none, because nothing is playing or it is on its first chunk
     */
    public boolean back() {
        Playback playback = current();
        if (playback == null) {
            return false;
        }

        // In a gap the previous chunk is the one that was just hidden
        int target = playback.inGap ? playback.index : playback.index - 1;
        if (target < 0) {
            return false;
        }

        showChunk(playback, target);
        return true;
    }

    /**
     * Show the line again from its first chunk
     * @return false if nothing is playing
     */
    public boolean restart() {
        Playback playback = current();
        if (playback == null) {
            return false;
        }

        showChunk(playback, 0);
        return true;
    }

    /**
     * Let player-paced text that is on its last chunk fade out as usual once the dialogue has closed, and
     * hide any that still has chunks left
     */
    public void releasePaced() {
        active.removeIf(playback -> {
            if (!playback.paced) {
                return false;
            }

            if (playback.hasMore()) {
                hide(playback.actor);
                return true;
            }

            playback.paced = false;
            playback.remainingCycles = Math.max(1, toCycles(config.overheadDurationMs()));
            playback.actor.setOverheadCycle(playback.remainingCycles);
            return false;
        });
    }

    /**
     * Hides any overhead text being played and drops queued chunks
     */
    public void clear() {
        for (Playback playback : active) {
            hide(playback.actor);
        }
        active.clear();
    }

    private Playback current() {
        return active.isEmpty() ? null : active.get(active.size() - 1);
    }

    private void play(Actor actor, Dialogue dialogue, Color color, boolean replay) {
        clear();

        List<Chunk> chunks = new ArrayList<>(ChunkUtils.split(dialogue.getText(), config.truncateOverheadText()));
        if (chunks.isEmpty()) {
            return;
        }

        Playback playback = new Playback(actor, color, chunks, replay, config.pacedChunks());
        active.add(playback);
        showChunk(playback, 0);
    }

    /**
     * @return false once the final chunk has finished and playback is done
     */
    private boolean tick(Playback playback) {
        playback.elapsedCycles++;

        if (playback.paced) {
            playback.actor.setOverheadCycle(HOLD_CYCLES);
            render(playback);
            return true;
        }

        if (--playback.remainingCycles > 0) {
            if (!playback.inGap) {
                render(playback);
            }
            return true;
        }

        if (playback.inGap) {
            showChunk(playback, playback.index + 1);
            return true;
        }

        if (!playback.hasMore()) {
            return false;
        }

        int gap = toCycles(config.overheadChunkGapMs());
        if (gap == 0) {
            showChunk(playback, playback.index + 1);
            return true;
        }

        hide(playback.actor);
        playback.inGap = true;
        playback.remainingCycles = gap;
        return true;
    }

    private void showChunk(Playback playback, int index) {
        playback.index = index;
        playback.chunk = playback.chunks.get(index).getText();
        playback.body = highlightService.tag(playback.chunk, playback.color);
        playback.inGap = false;
        playback.rendered = false;
        playback.elapsedCycles = 0;
        playback.remainingCycles = playback.paced
            ? HOLD_CYCLES
            : ChunkUtils.durationCycles(playback.chunk, toCycles(config.overheadTimePerWordMs()), toCycles(config.overheadDurationMs()));

        playback.actor.setOverheadCycle(playback.remainingCycles);
        render(playback);
    }

    /**
     * Sets the overhead text, with the more indicator shown at the end of a chunk that cuts a sentence short and
     * at the start of the chunk that finishes it. Only the indicator is tinted by the effect, and the actor is only touched
     * when its colour changes.
     */
    private void render(Playback playback) {
        String indicator = config.overheadMoreText().trim();
        // Only where one sentence is cut across chunks, not between sentences
        boolean leading = playback.index > 0 && playback.chunks.get(playback.index - 1).isSplitSentence() && !indicator.isEmpty();
        boolean trailing = playback.chunks.get(playback.index).isSplitSentence() && !indicator.isEmpty();

        Color indicatorColor = playback.color;
        if (leading || trailing) {
            Color effect = config.overheadMoreEffect().colourAt(playback.elapsedCycles, config.overheadMoreColor(), config.overheadMoreColor2());
            if (effect != null) {
                indicatorColor = effect;
            }
        }

        if (playback.rendered && Objects.equals(playback.shownColor, indicatorColor)) {
            return;
        }
        playback.rendered = true;
        playback.shownColor = indicatorColor;

        String marker = ColourUtils.wrap(indicator, indicatorColor);
        String text = (leading ? marker + " " : "") + playback.body + (trailing ? " " + marker : "");

        playback.actor.setOverheadText(text);
    }

    /**
     * Settings are in milliseconds, whereas the game's overhead timer counts in 20ms client ticks
     */
    private static int toCycles(int milliseconds) {
        return Math.max(0, milliseconds / DialogueConfig.MS_PER_CLIENT_TICK);
    }

    private static void hide(Actor actor) {
        actor.setOverheadText("");
        actor.setOverheadCycle(0);
    }
}
