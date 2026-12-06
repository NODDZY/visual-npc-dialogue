package com.npcdialogue;

import com.npcdialogue.model.OverheadEffect;
import net.runelite.client.config.*;

import java.awt.*;

@ConfigGroup(DialogueConfig.CONFIG_GROUP)
public interface DialogueConfig extends Config {
    String CONFIG_GROUP = "visualnpcdialogue";

    @ConfigItem(
        keyName = "disableDialogueDuringCutscene",
        name = "Hide during cutscenes",
        description = "Don't show chatbox or overhead dialogue while a cutscene is playing",
        position = 1
    )
    default boolean disableDialogueDuringCutscene() {
        return true;
    }

    @ConfigSection(
            name = "Chatbox",
            description = "Copy dialogue into the chatbox",
            position = 200
    )
    String SECTION_CHAT = "chatDialogue";

    @ConfigItem(
            keyName = "displayChatboxNpcDialogue",
            name = "Show NPC dialogue",
            description = "Add NPC dialogue to the chatbox",
            section = SECTION_CHAT,
            position = 201
    )
    default boolean displayChatboxNpcDialogue() {
        return true;
    }

    @ConfigItem(
            keyName = "displayChatboxPlayerDialogue",
            name = "Show player dialogue",
            description = "Add your own dialogue to the chatbox",
            section = SECTION_CHAT,
            position = 202
    )
    default boolean displayChatboxPlayerDialogue() {
        return true;
    }

    @Alpha
    @ConfigItem(
            keyName = "nameColor",
            name = "Name colour",
            description = "Colour of the speaker's name in the chatbox",
            section = SECTION_CHAT,
            position = 203
    )
    default Color nameColor() {
        return Color.BLACK;
    }

    @Alpha
    @ConfigItem(
            keyName = "contentColor",
            name = "Text colour",
            description = "Colour of the message text in the chatbox",
            section = SECTION_CHAT,
            position = 204
    )
    default Color contentColor() {
        return Color.BLUE;
    }

    @ConfigSection(
            name = "Overhead",
            description = "Show dialogue above heads",
            position = 300
    )
    String SECTION_OVERHEAD = "overheadDialogue";

    @ConfigItem(
            keyName = "displayOverheadNpcDialogue",
            name = "Show NPC dialogue",
            description = "Show NPC dialogue above the NPC's head",
            section = SECTION_OVERHEAD,
            position = 301
    )
    default boolean displayOverheadNpcDialogue() {
        return true;
    }

    @ConfigItem(
            keyName = "displayOverheadPlayerDialogue",
            name = "Show player dialogue",
            description = "Show your own dialogue above your head",
            section = SECTION_OVERHEAD,
            position = 302
    )
    default boolean displayOverheadPlayerDialogue() {
        return true;
    }

    @Alpha
    @ConfigItem(
            keyName = "npcOverheadColor",
            name = "NPC text colour",
            description = "Colour of NPC dialogue above their head<br>Yellow is the game's default and is left untouched",
            section = SECTION_OVERHEAD,
            position = 303
    )
    default Color npcOverheadColor() {
        return Color.YELLOW;
    }

    @Alpha
    @ConfigItem(
            keyName = "playerOverheadColor",
            name = "Player text colour",
            description = "Colour of your dialogue above your head<br>Yellow is the game's default and is left untouched",
            section = SECTION_OVERHEAD,
            position = 304
    )
    default Color playerOverheadColor() {
        return Color.YELLOW;
    }

    @Range(min = 0, max = 500)
    @ConfigItem(
        keyName = "durationOverheadText",
        name = "Display time",
        description = "How long each line stays up, in client ticks (50 = 1 second)<br>When chunking, this is the shortest a chunk will show for",
        section = SECTION_OVERHEAD,
        position = 305
    )
    default int durationOverheadText() {
        return 100;
    }

    @ConfigSection(
            name = "Chunking",
            description = "Split long overhead lines into timed chunks",
            position = 400
    )
    String SECTION_CHUNKING = "overheadChunking";

    @Range(min = 0, max = 200)
    @ConfigItem(
        keyName = "truncateOverheadText",
        name = "Max chunk length",
        description = "Split long lines into chunks of up to this many characters, shown one after another<br>Splits at the end of sentences first. A chunk is never fewer than 3 words, so can run slightly over.<br>0 shows each line whole",
        section = SECTION_CHUNKING,
        position = 401
    )
    default int truncateOverheadText() {
        return 0;
    }

    @Range(min = 0, max = 100)
    @ConfigItem(
        keyName = "overheadTimePerWord",
        name = "Time per word",
        description = "How long each word in a chunk adds to its display time, in client ticks (50 = 1 second)<br>Short chunks still use Display time",
        section = SECTION_CHUNKING,
        position = 402
    )
    default int overheadTimePerWord() {
        return 15;
    }

    @Range(min = 0, max = 100)
    @ConfigItem(
        keyName = "overheadChunkGap",
        name = "Gap between chunks",
        description = "How long the text disappears for between chunks, in client ticks (50 = 1 second)<br>0 switches straight to the next chunk",
        section = SECTION_CHUNKING,
        position = 403
    )
    default int overheadChunkGap() {
        return 15;
    }

    @ConfigItem(
        keyName = "overheadMoreText",
        name = "More indicator",
        description = "Text added to the end of a chunk when more is still to come<br>Leave blank for none",
        section = SECTION_CHUNKING,
        position = 404
    )
    default String overheadMoreText() {
        return "...";
    }

    @ConfigItem(
        keyName = "overheadMoreEffect",
        name = "Indicator effect",
        description = "Flash or glow colour effect on the more indicator, similar to the chat effects<br>Only the indicator changes colour, not the text",
        section = SECTION_CHUNKING,
        position = 405
    )
    default OverheadEffect overheadMoreEffect() {
        return OverheadEffect.FLASH_1;
    }

    @ConfigItem(
        keyName = "holdUntilChunksPlayed",
        name = "Hold dialogue until played",
        description = "Block the continue button until every chunk has been shown, so none are skipped<br>Releases once the last chunk appears",
        section = SECTION_CHUNKING,
        position = 406
    )
    default boolean holdUntilChunksPlayed() {
        return false;
    }

    @ConfigSection(
            name = "Highlights",
            description = "Colour names mentioned in dialogue",
            position = 450,
            closedByDefault = true
    )
    String SECTION_HIGHLIGHTS = "highlights";

    @Alpha
    @ConfigItem(
        keyName = "highlightNpcColor",
        name = "NPC name colour",
        description = "Colour for the names of NPCs nearby, in the chatbox and overhead<br>Leave unset to use the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 451
    )
    default Color highlightNpcColor() {
        return null;
    }

    @Alpha
    @ConfigItem(
        keyName = "highlightItemColor",
        name = "Item name colour",
        description = "Colour for items in your inventory, equipment and bank, in the chatbox and overhead<br>Leave unset to use the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 452
    )
    default Color highlightItemColor() {
        return null;
    }

    @Alpha
    @ConfigItem(
        keyName = "highlightOtherColor",
        name = "Place / other name colour",
        description = "Colour for other capitalised names in the middle of a sentence, such as places like Varrock<br>Names starting a sentence are skipped unless they are two or more words<br>Leave unset to use the normal text colour",
        section = SECTION_HIGHLIGHTS,
        position = 453
    )
    default Color highlightOtherColor() {
        return null;
    }

    @ConfigSection(
            name = "Replay",
            description = "Hotkeys to read dialogue again",
            position = 480,
            closedByDefault = true
    )
    String SECTION_REPLAY = "replay";

    @ConfigItem(
        keyName = "replayPreviousKey",
        name = "Previous line",
        description = "Show the line before this one in the conversation<br>Use a modifier such as Ctrl or Alt, or the key will also type into the chat",
        section = SECTION_REPLAY,
        position = 481
    )
    default Keybind replayPreviousKey() {
        return Keybind.NOT_SET;
    }

    @ConfigItem(
        keyName = "replayNextKey",
        name = "Next line",
        description = "Show the line after this one in the conversation<br>Use a modifier such as Ctrl or Alt, or the key will also type into the chat",
        section = SECTION_REPLAY,
        position = 482
    )
    default Keybind replayNextKey() {
        return Keybind.NOT_SET;
    }

    @ConfigItem(
        keyName = "replayCurrentKey",
        name = "Replay line",
        description = "Show the current line again<br>Use a modifier such as Ctrl or Alt, or the key will also type into the chat",
        section = SECTION_REPLAY,
        position = 483
    )
    default Keybind replayCurrentKey() {
        return Keybind.NOT_SET;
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
