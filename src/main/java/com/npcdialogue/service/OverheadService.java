package com.npcdialogue.service;

import com.npcdialogue.DialogueConfig;
import com.npcdialogue.model.Dialogue;
import com.npcdialogue.util.ChunkUtils;
import com.npcdialogue.util.ColourUtils;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import javax.inject.Inject;

@Slf4j
public class OverheadService {
    private static class Playback {
        private final Actor actor;
        private final Color color;
        private final Deque<String> pending;
        private final boolean replay;
        private String chunk;
        private String body;
        private boolean more;
        private boolean continued;
        private boolean inGap;
        private boolean rendered;
        private Color shownColor;
        private int totalCycles;
        private int remainingCycles;

        private Playback(Actor actor, Color color, Deque<String> pending, boolean replay) {
            this.actor = actor;
            this.color = color;
            this.pending = pending;
            this.replay = replay;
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
        return active.stream().anyMatch(playback -> !playback.replay && (playback.inGap || !playback.pending.isEmpty()));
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

    private void play(Actor actor, Dialogue dialogue, Color color, boolean replay) {
        clear();

        Deque<String> chunks = new ArrayDeque<>(ChunkUtils.chunk(dialogue.getText(), config.truncateOverheadText()));
        if (chunks.isEmpty()) {
            return;
        }

        Playback playback = new Playback(actor, color, chunks, replay);
        active.add(playback);
        show(playback);
    }

    /**
     * @return false once the final chunk has finished and playback is done
     */
    private boolean tick(Playback playback) {
        if (--playback.remainingCycles > 0) {
            if (!playback.inGap) {
                render(playback);
            }
            return true;
        }

        if (playback.inGap) {
            show(playback);
            return true;
        }

        if (playback.pending.isEmpty()) {
            return false;
        }

        int gap = Math.max(0, config.overheadChunkGap());
        if (gap == 0) {
            show(playback);
            return true;
        }

        hide(playback.actor);
        playback.inGap = true;
        playback.remainingCycles = gap;
        return true;
    }

    private void show(Playback playback) {
        // Every chunk after the first carries on from the one before
        playback.continued = playback.chunk != null;
        playback.chunk = playback.pending.poll();
        playback.body = highlightService.tag(playback.chunk, playback.color);
        playback.more = !playback.pending.isEmpty();
        playback.inGap = false;
        playback.rendered = false;
        playback.totalCycles = ChunkUtils.durationCycles(playback.chunk, config.overheadTimePerWord(), config.durationOverheadText());
        playback.remainingCycles = playback.totalCycles;

        playback.actor.setOverheadCycle(playback.totalCycles);
        render(playback);
    }

    /**
     * Sets the overhead text, with the more indicator shown before a chunk that continues on from the last and
     * after one with more to follow. Only the indicator is tinted by the effect, and the actor is only touched
     * when its colour changes.
     */
    private void render(Playback playback) {
        String indicator = config.overheadMoreText().trim();
        boolean leading = playback.continued && !indicator.isEmpty();
        boolean trailing = playback.more && !indicator.isEmpty();

        Color indicatorColor = playback.color;
        if (leading || trailing) {
            Color effect = config.overheadMoreEffect().colourAt(playback.totalCycles - playback.remainingCycles);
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

    private static void hide(Actor actor) {
        actor.setOverheadText("");
        actor.setOverheadCycle(0);
    }
}
