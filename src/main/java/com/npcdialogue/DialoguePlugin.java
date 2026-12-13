package com.npcdialogue;

import com.google.inject.Provides;
import com.npcdialogue.model.Dialogue;
import com.npcdialogue.service.ChatboxService;
import com.npcdialogue.service.HighlightService;
import com.npcdialogue.service.OverheadService;
import com.npcdialogue.util.ConversationHistory;
import com.npcdialogue.util.DialogueUtils;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.HotkeyListener;
import net.runelite.client.util.Text;

import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.inject.Inject;

import static net.runelite.api.gameval.VarbitID.CUTSCENE_STATUS;

@Slf4j
@PluginDescriptor(
    name = "Visual NPC Dialogue",
    description = "Adds dialogue to the chatbox and above NPCs heads",
    tags = { "npc", "dialogue", "chat" }
)
public class DialoguePlugin extends Plugin {
    private static final int SCRIPT_CHAT_DIALOGUE = 600;
    private static final int DIALOGUE_CLOSED_TICKS = 5;
    private static final int[] CONTINUE_BUTTONS = {
        InterfaceID.ChatLeft.CONTINUE,
        InterfaceID.ChatRight.CONTINUE,
        InterfaceID.ChatBoth.CONTINUE,
        InterfaceID.Messagebox.CONTINUE,
        InterfaceID.MessageboxTitled.CONTINUE,
        InterfaceID.ObjectboxDouble.PAUSEBUTTON
    };

    @Inject private Client client;
    @Inject private DialogueConfig config;
    @Inject private ChatboxService chatboxService;
    @Inject private OverheadService overheadService;
    @Inject private HighlightService highlightService;
    @Inject private KeyManager keyManager;
    @Inject private ClientThread clientThread;
    @Inject private ConfigManager configManager;

    private NPC lastInteractedActor = null;
    private final ConversationHistory history = new ConversationHistory();

    // Read on the AWT thread by the hotkeys, written on the client thread each tick
    private volatile boolean dialogueOpen = false;
    private int dialogueClosedTicks = 0;

    private final HotkeyListener previousHotkey = hotkey(() -> config.replayPreviousKey(), this::stepPrevious);
    private final HotkeyListener nextHotkey = hotkey(() -> config.replayNextKey(), this::stepNext);
    private final HotkeyListener restartHotkey = hotkey(() -> config.replayCurrentKey(), this::restartLine);

    @Provides
    DialogueConfig provideConfig(ConfigManager configManager) {
        return configManager.getConfig(DialogueConfig.class);
    }

    @Override
    protected void startUp() {
        migrateLegacySettings();

        keyManager.registerKeyListener(previousHotkey);
        keyManager.registerKeyListener(nextHotkey);
        keyManager.registerKeyListener(restartHotkey);

        // Containers that loaded before the plugin started will not fire a change event
        clientThread.invokeLater(() -> {
            for (int containerId : new int[] { InventoryID.INV, InventoryID.WORN, InventoryID.BANK }) {
                highlightService.refresh(containerId, client.getItemContainer(containerId));
            }
        });
    }

    @Override
    protected void shutDown() {
        keyManager.unregisterKeyListener(previousHotkey);
        keyManager.unregisterKeyListener(nextHotkey);
        keyManager.unregisterKeyListener(restartHotkey);

        dialogueOpen = false;
        clientThread.invoke(overheadService::clear);
        highlightService.clear();
        history.clear();
        lastInteractedActor = null;
    }

    /**
     * Time settings used to be counted in 20ms client ticks, which nobody could reason about, so they are now in
     * milliseconds under new keys. Carry any value already saved over, then drop the old key.
     */
    private void migrateLegacySettings() {
        Map<String, String> legacyKeys = new LinkedHashMap<>();
        legacyKeys.put("durationOverheadText", "overheadDurationMs");
        legacyKeys.put("overheadTimePerWord", "overheadTimePerWordMs");
        legacyKeys.put("overheadChunkGap", "overheadChunkGapMs");

        legacyKeys.forEach((legacyKey, key) -> {
            String legacy = configManager.getConfiguration(DialogueConfig.CONFIG_GROUP, legacyKey);
            if (legacy == null) {
                return;
            }

            if (configManager.getConfiguration(DialogueConfig.CONFIG_GROUP, key) == null) {
                try {
                    configManager.setConfiguration(DialogueConfig.CONFIG_GROUP, key, Integer.parseInt(legacy.trim()) * DialogueConfig.MS_PER_CLIENT_TICK);
                } catch (NumberFormatException e) {
                    log.debug("Ignoring unreadable legacy setting {}: {}", legacyKey, legacy);
                }
            }
            configManager.unsetConfiguration(DialogueConfig.CONFIG_GROUP, legacyKey);
        });
    }

    /**
     * A hotkey that only does anything while a dialogue box is open. The key press is consumed then, so for
     * example an arrow key does not also turn the camera, and is left alone the rest of the time.
     * Hotkeys fire on the AWT thread, so the action hops onto the client thread before touching the game.
     */
    private HotkeyListener hotkey(Supplier<Keybind> keybind, Runnable action) {
        return new HotkeyListener(keybind) {
            @Override
            public void keyPressed(KeyEvent event) {
                if (dialogueOpen && keybind.get().matches(event)) {
                    event.consume();
                }
                super.keyPressed(event);
            }

            @Override
            public void hotkeyPressed() {
                clientThread.invoke(() -> {
                    if (dialogueOpen) {
                        action.run();
                    }
                });
            }
        };
    }

    /**
     * Previous hotkey: the chunk before this one, then the line before this one
     */
    private void stepPrevious() {
        if (!overheadService.back()) {
            replay(history.previous());
        }
    }

    /**
     * Next hotkey: the next chunk, then the next line when replaying older ones, then continue the dialogue
     */
    private void stepNext() {
        if (overheadService.advance()) {
            return;
        }

        Dialogue next = history.next();
        if (next != null) {
            replay(next);
        } else if (config.nextContinues()) {
            continueDialogue();
        }
    }

    private void restartLine() {
        if (!overheadService.restart()) {
            replay(history.current());
        }
    }

    /**
     * Presses "Click here to continue" once, as if it had been clicked
     */
    private void continueDialogue() {
        Widget button = findContinueButton();
        if (button == null) {
            return;
        }

        client.menuAction(button.getIndex(), button.getId(), MenuAction.WIDGET_CONTINUE, 0, -1, "Continue", "");
    }

    /**
     * @return The "Click here to continue" button of whichever dialogue box is open, or null if there is none
     */
    private Widget findContinueButton() {
        for (int id : CONTINUE_BUTTONS) {
            Widget button = client.getWidget(id);
            if (button != null && !button.isHidden()) {
                return button;
            }
        }

        return null;
    }

    /**
     * Shows an earlier line again, above the speaker where possible and in the chatbox otherwise.
     * Replays are not recorded, so they never move the history.
     */
    private void replay(Dialogue dialogue) {
        if (dialogue == null) {
            return;
        }

        if (dialogue.getType() == Dialogue.Type.PLAYER && config.displayOverheadPlayerDialogue()) {
            overheadService.setOverheadTextPlayer(dialogue, true);
            return;
        }

        if (dialogue.getType() == Dialogue.Type.NPC && config.displayOverheadNpcDialogue()) {
            NPC actor = findActor(dialogue.getName());
            if (actor != null) {
                overheadService.setOverheadTextNpc(actor, dialogue, true);
                return;
            }
        }

        chatboxService.addDialogMessage(dialogue);
    }

    /**
     * Looks at current dialogue and stores it if valid
     * @param dialogue Dialogue to process and display
     */
    private void processDialogue(Dialogue dialogue) {
        if (DialogueUtils.isIgnoredActor(config.ignoredNPCs(), dialogue.getName())) {
            return;
        }
        history.record(dialogue);
        displayDialogue(dialogue);
    }

    private void displayDialogue(Dialogue dialogue) {
        if (dialogue.getType() == Dialogue.Type.PLAYER) {
            if (config.displayChatboxPlayerDialogue()) {
                chatboxService.addDialogMessage(dialogue);
            }
            if (config.displayOverheadPlayerDialogue()) {
                overheadService.setOverheadTextPlayer(dialogue, false);
            }
        }

        if (dialogue.getType() == Dialogue.Type.NPC) {
            if (config.displayChatboxNpcDialogue()) {
                chatboxService.addDialogMessage(dialogue);
            }
            if (config.displayOverheadNpcDialogue()) {
                NPC actor = findActor(dialogue.getName());
                if (actor == null) {
                    log.debug("No valid actor found for NPC overhead dialogue, skipping overhead");
                    return;
                }
                lastInteractedActor = actor;
                overheadService.setOverheadTextNpc(actor, dialogue, false);
            }
        }
    }

    /**
     * Whether a box with a continue button is open: NPC and player speech, but also two-speaker boxes and
     * plain message boxes, which this plugin does not copy but the hotkeys can still continue
     */
    private boolean isDialogueVisible() {
        return client.getWidget(InterfaceID.ChatLeft.UNIVERSE) != null
            || client.getWidget(InterfaceID.ChatRight.UNIVERSE) != null
            || findContinueButton() != null;
    }

    /**
     * Finds NPC based on name, interaction and stored Actor
     */
    private NPC findActor(String name) {
        Actor interacting = client.getLocalPlayer() == null ? null : client.getLocalPlayer().getInteracting();
        if (interacting instanceof NPC) {
            NPC interactingNpc = (NPC) interacting;
            if (name.equals(interactingNpc.getName()) && interactingNpc.getId() != -1) {
                return interactingNpc;
            }
        }

        if (lastInteractedActor != null && lastInteractedActor.getId() != -1 && name.equals(lastInteractedActor.getName())) {
            return lastInteractedActor;
        }

        NPC matchingNpc = null;
        for (NPC npc : client.getTopLevelWorldView().npcs()) {
            if (npc.getId() != -1 && name.equals(npc.getName())) {
                if (matchingNpc != null) {
                    log.debug("Multiple NPCs named {} found; skipping overhead dialogue", name);
                    return null;
                }
                matchingNpc = npc;
            }
        }

        return matchingNpc;
    }

    @Subscribe
    public void onScriptPostFired(ScriptPostFired event) {
        if (event.getScriptId() != SCRIPT_CHAT_DIALOGUE) return;
        if (config.disableDialogueDuringCutscene() && client.getVarbitValue(CUTSCENE_STATUS) == 1) return;

        Widget text;
        Widget name;

        if (client.getWidget(InterfaceID.ChatLeft.UNIVERSE) != null) {
            // NPC
            text = client.getWidget(InterfaceID.ChatLeft.TEXT);
            name = client.getWidget(InterfaceID.ChatLeft.NAME);
        } else if (client.getWidget(InterfaceID.ChatRight.UNIVERSE) != null) {
            // PLAYER
            text = client.getWidget(InterfaceID.ChatRight.TEXT);
            name = client.getWidget(InterfaceID.ChatRight.NAME);
        } else {
            log.debug("Could not find dialogue widgets post script");
            return;
        }
        if (text == null || name == null) return;

        boolean isPlayer = name.getText().equals(client.getLocalPlayer().getName());

        processDialogue(new Dialogue(name.getText(), Text.sanitizeMultilineText(text.getText()), isPlayer ? Dialogue.Type.PLAYER : Dialogue.Type.NPC));
    }

    @Subscribe
    public void onMenuOptionClicked(MenuOptionClicked event) {
        if (event.getMenuAction() == MenuAction.WIDGET_CONTINUE && isDialogueVisible()) {
            if ((config.holdUntilChunksPlayed() || config.pacedChunks()) && overheadService.hasUpcomingChunks()) {
                event.consume();
                // Player-paced chunks use the continue press to show the next chunk instead
                if (config.pacedChunks()) {
                    overheadService.advance();
                }
                return;
            }

            // The line has been read, so the text above the head has done its job
            if (config.hideOverheadOnContinue()) {
                overheadService.clear();
            }
        }

        switch (event.getMenuAction()) {
            case WIDGET_TARGET_ON_NPC:
            case NPC_FIRST_OPTION:
            case NPC_SECOND_OPTION:
            case NPC_THIRD_OPTION:
            case NPC_FOURTH_OPTION:
            case NPC_FIFTH_OPTION:
                NPC npc = event.getMenuEntry().getNpc();
                if (npc != null) {
                    lastInteractedActor = npc;
                    log.debug("Selected actor: {} ({})", npc.getName(), npc.getId());
                }
                break;
            default:
                break;
        }
    }

    @Subscribe
    public void onInteractingChanged(InteractingChanged event) {
        if (event.getSource() != client.getLocalPlayer() || !(event.getTarget() instanceof NPC)) {
            return;
        }

        lastInteractedActor = (NPC) event.getTarget();
        log.debug("Interacted with actor: {} ({})", lastInteractedActor.getName(), lastInteractedActor.getId());
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event) {
        highlightService.refresh(event.getContainerId(), event.getItemContainer());
    }

    @Subscribe
    public void onClientTick(ClientTick event) {
        overheadService.onClientTick();

        boolean open = isDialogueVisible();
        dialogueOpen = open;
        dialogueClosedTicks = open ? 0 : dialogueClosedTicks + 1;

        // Brief gaps between one line and the next are not a close, so wait a few ticks
        if (dialogueClosedTicks == DIALOGUE_CLOSED_TICKS) {
            overheadService.releasePaced();
        }
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged gameStateChanged) {
        switch (gameStateChanged.getGameState()) {
            case CONNECTION_LOST:
            case HOPPING:
            case LOGIN_SCREEN:
                lastInteractedActor = null;
                overheadService.clear();
                highlightService.clear();
                history.clear();
                break;
            default:
                break;
        }
    }
}
