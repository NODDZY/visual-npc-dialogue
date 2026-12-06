package com.npcdialogue.service;

import com.npcdialogue.DialogueConfig;
import com.npcdialogue.model.Dialogue;
import com.npcdialogue.util.ChunkUtils;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.client.util.ColorUtil;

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
        private String chunk;
        private boolean more;
        private boolean inGap;
        private boolean rendered;
        private Color shownColor;
        private int totalCycles;
        private int remainingCycles;

        private Playback(Actor actor, Color color, Deque<String> pending) {
            this.actor = actor;
            this.color = color;
            this.pending = pending;
        }
    }

    @Inject private Client client;
    @Inject private DialogueConfig config;

    private final List<Playback> active = new ArrayList<>();

    public void setOverheadTextNpc(Actor npc, Dialogue dialogue) {
        play(npc, dialogue, config.npcOverheadColor());
        log.debug("Set overhead dialogue for {} to: {}", npc.getName(), dialogue.getText());
    }

    public void setOverheadTextPlayer(Dialogue dialogue) {
        play(client.getLocalPlayer(), dialogue, config.playerOverheadColor());
        log.debug("Set overhead dialogue for player to: {}", dialogue.getText());
    }

    /**
     * Advances chunk playback, called once per client tick (20ms)
     */
    public void onClientTick() {
        active.removeIf(playback -> !tick(playback));
    }

    /**
     * Whether any overhead chunks are still waiting to be shown
     */
    public boolean hasUpcomingChunks() {
        return active.stream().anyMatch(playback -> playback.inGap || !playback.pending.isEmpty());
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

    private void play(Actor actor, Dialogue dialogue, Color color) {
        clear();

        Deque<String> chunks = new ArrayDeque<>(ChunkUtils.chunk(dialogue.getText(), config.truncateOverheadText()));
        if (chunks.isEmpty()) {
            return;
        }

        Playback playback = new Playback(actor, color, chunks);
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
        playback.chunk = playback.pending.poll();
        playback.more = !playback.pending.isEmpty();
        playback.inGap = false;
        playback.rendered = false;
        playback.totalCycles = ChunkUtils.durationCycles(playback.chunk, config.overheadTimePerWord(), config.durationOverheadText());
        playback.remainingCycles = playback.totalCycles;

        playback.actor.setOverheadCycle(playback.totalCycles);
        render(playback);
    }

    /**
     * Sets the overhead text, with the more indicator tinted by the effect on chunks that have more to follow.
     * Only touches the actor when the indicator colour changes.
     */
    private void render(Playback playback) {
        String indicator = playback.more ? config.overheadMoreText().trim() : "";

        Color indicatorColor = playback.color;
        if (!indicator.isEmpty()) {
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

        String text = colorOverheadText(playback.chunk, playback.color);
        if (!indicator.isEmpty()) {
            text += " " + colorOverheadText(indicator, indicatorColor);
        }

        playback.actor.setOverheadText(text);
    }

    private static void hide(Actor actor) {
        actor.setOverheadText("");
        actor.setOverheadCycle(0);
    }

    private static String colorOverheadText(String text, Color color) {
        if (color == null || color.equals(Color.YELLOW)) {
            return text;
        }

        return ColorUtil.wrapWithColorTag(text, color);
    }
}
