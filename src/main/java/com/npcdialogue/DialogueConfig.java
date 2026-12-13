package com.npcdialogue;

import com.npcdialogue.model.OverheadEffect;
import net.runelite.client.config.*;

import java.awt.*;

@ConfigGroup(DialogueConfig.CONFIG_GROUP)
public interface DialogueConfig extends Config {
    String CONFIG_GROUP = "visualnpcdialogue";
    // How long the game's overhead timer counts in, which time settings are converted into
    int MS_PER_CLIENT_TICK = 20;
    // Highlight colours left at this slightly darker yellow are treated as unset, so names keep the normal text colour
    Color HIGHLIGHT_UNSET = new Color(0xFEFF00);

    // Top level: what to show, and how long lines are handled

    @ConfigItem(
        keyName = "disableDialogueDuringCutscene",
        name = "Hide during cutscenes",
        description = "Don't show chatbox or overhead dialogue while a cutscene is playing",
        position = 1
    )
    default boolean disableDialogueDuringCutscene() {
        return true;
    }

    @ConfigItem(
        keyName = "displayChatboxNpcDialogue",
        name = "NPC chatbox dialogue",
        description = "Copy what NPCs say into the chatbox",
        position = 2
    )
    default boolean displayChatboxNpcDialogue() {
        return true;
    }

    @ConfigItem(
        keyName = "displayChatboxPlayerDialogue",
        name = "Player chatbox dialogue",
        description = "Copy what you say into the chatbox",
        position = 3
    )
    default boolean displayChatboxPlayerDialogue() {
        return true;
    }

    @ConfigItem(
        keyName = "displayOverheadNpcDialogue",
        name = "NPC overhead dialogue",
        description = "Show what NPCs say above their heads",
        position = 4
    )
    default boolean displayOverheadNpcDialogue() {
        return true;
    }

    @ConfigItem(
        keyName = "displayOverheadPlayerDialogue",
        name = "Player overhead dialogue",
        description = "Show what you say above your head",
        position = 5
    )
    default boolean displayOverheadPlayerDialogue() {
        return true;
    }

    @Range(min = 0, max = 200)
    @Units(" chars")
    @ConfigItem(
        keyName = "truncateOverheadText",
        name = "Split long overhead lines",
        description = "Split overhead lines longer than this into chunks, shown one after another<br>Breaks at the end of sentences where it can, splits a long sentence into evenly sized chunks, and never leaves fewer than 3 words on their own<br>0 shows each line whole",
        position = 6
    )
    default int truncateOverheadText() {
        return 0;
    }

    @ConfigItem(
        keyName = "pacedChunks",
        name = "Step through chunks yourself",
        description = "Keep each chunk up until you move on, instead of timing out<br>Space, clicking continue or the Next hotkey shows the next chunk, and the dialogue only continues after the last one<br>The Timed chunks settings are ignored",
        position = 7
    )
    default boolean pacedChunks() {
        return false;
    }

    @ConfigItem(
        keyName = "hideOverheadOnContinue",
        name = "Hide when continued",
        description = "Hide the overhead text as soon as you continue the dialogue, instead of letting it fade out<br>Applies to clicking, space and the Next hotkey",
        position = 8
    )
    default boolean hideOverheadOnContinue() {
        return true;
    }

    // Appearance

    @ConfigSection(
            name = "Chatbox appearance",
            description = "Colours for dialogue copied into the chatbox",
            position = 200
    )
    String SECTION_CHAT = "chatDialogue";

    @Alpha
    @ConfigItem(
            keyName = "nameColor",
            name = "Name colour",
            description = "Colour of the speaker's name in the chatbox",
            section = SECTION_CHAT,
            position = 201
    )
    default Color nameColor() {
        return Color.BLACK;
    }

    @Alpha
    @ConfigItem(
            keyName = "contentColor",
            name = "Text colour",
            description = "Colour of what is said in the chatbox",
            section = SECTION_CHAT,
            position = 202
    )
    default Color contentColor() {
        return Color.BLUE;
    }

    @ConfigSection(
            name = "Overhead appearance",
            description = "Colours and timing for dialogue above heads",
            position = 300
    )
    String SECTION_OVERHEAD = "overheadDialogue";

    @Alpha
    @ConfigItem(
            keyName = "npcOverheadColor",
            name = "NPC text colour",
            description = "Colour of what NPCs say above their heads<br>Yellow is the game's own colour, and is left untouched",
            section = SECTION_OVERHEAD,
            position = 301
    )
    default Color npcOverheadColor() {
        return Color.YELLOW;
    }

    @Alpha
    @ConfigItem(
            keyName = "playerOverheadColor",
            name = "Player text colour",
            description = "Colour of what you say above your head<br>Yellow is the game's own colour, and is left untouched",
            section = SECTION_OVERHEAD,
            position = 302
    )
    default Color playerOverheadColor() {
        return Color.YELLOW;
    }

    @Range(min = 0, max = 10000)
    @Units(Units.MILLISECONDS)
    @ConfigItem(
        keyName = "overheadDurationMs",
        name = "Display time",
        description = "How long a line, or each chunk of one, stays up<br>A chunk with many words stays up longer",
        section = SECTION_OVERHEAD,
        position = 303
    )
    default int overheadDurationMs() {
        return 2000;
    }

    // Chunk behaviour

    @ConfigSection(
            name = "Timed chunks",
            description = "How chunks are timed when you are not stepping through them yourself",
            position = 400,
            closedByDefault = true
    )
    String SECTION_TIMING = "timedChunks";

    @Range(min = 0, max = 2000)
    @Units(Units.MILLISECONDS)
    @ConfigItem(
        keyName = "overheadTimePerWordMs",
        name = "Time per word",
        description = "Extra time each word adds to a chunk<br>A short chunk still shows for the Display time",
        section = SECTION_TIMING,
        position = 401
    )
    default int overheadTimePerWordMs() {
        return 300;
    }

    @Range(min = 0, max = 2000)
    @Units(Units.MILLISECONDS)
    @ConfigItem(
        keyName = "overheadChunkGapMs",
        name = "Gap between chunks",
        description = "How long the text disappears for between chunks<br>0 switches straight to the next chunk",
        section = SECTION_TIMING,
        position = 402
    )
    default int overheadChunkGapMs() {
        return 300;
    }

    @ConfigItem(
        keyName = "holdUntilChunksPlayed",
        name = "Block continue until shown",
        description = "Ignore continue presses until the last chunk has appeared, so none are skipped<br>Stepping through chunks yourself already does this",
        section = SECTION_TIMING,
        position = 403
    )
    default boolean holdUntilChunksPlayed() {
        return false;
    }

    @ConfigSection(
            name = "More indicator",
            description = "Marks where a long sentence is cut across two chunks",
            position = 420,
            closedByDefault = true
    )
    String SECTION_INDICATOR = "moreIndicator";

    @ConfigItem(
        keyName = "overheadMoreText",
        name = "Indicator text",
        description = "Shown at the end of a chunk that cuts a sentence short, and at the start of the chunk that finishes it, such as ...<br>Not shown between sentences<br>Leave blank for none",
        section = SECTION_INDICATOR,
        position = 421
    )
    default String overheadMoreText() {
        return "...";
    }

    @ConfigItem(
        keyName = "overheadMoreEffect",
        name = "Indicator effect",
        description = "Colour effect on the indicator. The \"your colour\" options use the two colours below.<br>Only the indicator changes colour, not the text",
        section = SECTION_INDICATOR,
        position = 422
    )
    default OverheadEffect overheadMoreEffect() {
        return OverheadEffect.GLOW_CUSTOM;
    }

    @ConfigItem(
        keyName = "overheadMoreColor",
        name = "Indicator colour",
        description = "First colour for the \"your colour\" effects<br>The default is the blue of \"Click here to continue\"",
        section = SECTION_INDICATOR,
        position = 423
    )
    default Color overheadMoreColor() {
        return new Color(0x0000FF);
    }

    @ConfigItem(
        keyName = "overheadMoreColor2",
        name = "Indicator second colour",
        description = "Second colour, which flash swaps to and glow fades to<br>Solid ignores it",
        section = SECTION_INDICATOR,
        position = 424
    )
    default Color overheadMoreColor2() {
        return new Color(0x6699FF);
    }

    // Extras

    @ConfigSection(
            name = "Highlights",
            description = "Colour names mentioned in dialogue, in the chatbox and overhead",
            position = 450,
            closedByDefault = true
    )
    String SECTION_HIGHLIGHTS = "highlights";

    @Alpha
    @ConfigItem(
        keyName = "highlightNpcColor",
        name = "NPC name colour",
        description = "Colour for the names of NPCs nearby<br>Leave as the default yellow to keep the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 451
    )
    default Color highlightNpcColor() {
        return HIGHLIGHT_UNSET;
    }

    @Alpha
    @ConfigItem(
        keyName = "highlightItemColor",
        name = "Item name colour",
        description = "Colour for items in your inventory, equipment and bank<br>Leave as the default yellow to keep the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 452
    )
    default Color highlightItemColor() {
        return HIGHLIGHT_UNSET;
    }

    @Alpha
    @ConfigItem(
        keyName = "highlightOtherColor",
        name = "Other",
        description = "Colour for other capitalised names in the middle of a sentence, such as places, stage directions.<br>Leave as the default yellow to keep the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 453
    )
    default Color highlightOtherColor() {
        return HIGHLIGHT_UNSET;
    }

    @ConfigSection(
            name = "Hotkeys",
            description = "Step through dialogue from the keyboard<br>These only work while a dialogue box is open, and the key does nothing else then<br>Bind a key with Ctrl or Alt so it doesn't clash with typing",
            position = 480,
            closedByDefault = true
    )
    String SECTION_HOTKEYS = "replay";

    @ConfigItem(
        keyName = "replayPreviousKey",
        name = "Previous chunk / line",
        description = "Show the previous chunk, or the previous line when already on the first chunk",
        section = SECTION_HOTKEYS,
        position = 481
    )
    default Keybind replayPreviousKey() {
        return Keybind.NOT_SET;
    }

    @ConfigItem(
        keyName = "replayNextKey",
        name = "Next chunk / line",
        description = "Show the next chunk, then the next line when replaying earlier ones, then continue the dialogue",
        section = SECTION_HOTKEYS,
        position = 482
    )
    default Keybind replayNextKey() {
        return Keybind.NOT_SET;
    }

    @ConfigItem(
        keyName = "replayCurrentKey",
        name = "Restart line",
        description = "Show the current line again from its first chunk",
        section = SECTION_HOTKEYS,
        position = 483
    )
    default Keybind replayCurrentKey() {
        return Keybind.NOT_SET;
    }

    @ConfigItem(
        keyName = "nextContinues",
        name = "Next key continues dialogue",
        description = "When there is nothing left to show, the Next key also presses \"Click here to continue\" for you<br>One key press sends one continue",
        section = SECTION_HOTKEYS,
        position = 484
    )
    default boolean nextContinues() {
        return true;
    }

    @ConfigSection(
            name = "Ignore List",
            description = "NPCs to leave out",
            position = 500,
            closedByDefault = true
    )
    String SECTION_IGNORE_LIST = "ignoreList";

    @ConfigItem(
        keyName = "ignoredNPCs",
        name = "Ignored NPCs",
        description = "NPCs to ignore, separated by commas<br>Use * as a wildcard, e.g. Guard*",
        position = 501,
        section = SECTION_IGNORE_LIST
    )
    default String ignoredNPCs() {
        return "";
    }
}
