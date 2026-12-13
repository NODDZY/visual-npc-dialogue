# Visual NPC Dialogue

Visual NPC Dialogue shows NPC and Player dialogue overhead and in the chatbox.

![Example GIF](.github/assets/visual-npc-dialogue__cooks-assistant.gif)

### Features

- Toggle NPC / Player dialogue in the chatbox and overhead
- Configure chatbox name and message colors independently
- Set separate overhead colors for NPCs and Player
- Adjust how long overhead text stays visible
- Hide overhead text as soon as you continue the dialogue
- Disable features during cutscenes (enabled by default)
- Exclude NPCs by name in a list, with wildcard support
- NPC [suffixes](https://oldschool.runescape.wiki/w/Suffixes) are omitted from chatbox dialogue

### Chunked dialogue

Long overhead lines can be split into chunks, shown one after another. This is off until you set **Split long overhead lines** to a length.

- Splits at the end of sentences first, then evenly on word boundaries, never leaving fewer than 3 words on their own
- Marks a split sentence with a `...` that flashes or glows in colours of your choice
- Each chunk is timed by its word count, or step through them yourself with space, clicking continue or the Next hotkey
- Colours the names of nearby NPCs, items you're carrying and other names such as places and `*stage directions*` (each off until you pick a colour)
- Previous / Next / Restart hotkeys step through chunks and earlier lines while a dialogue is open (unbound by default)

### About

Visual NPC Dialogue is an open-source plugin for [RuneLite](https://runelite.net/). It is distributed under the [BSD 2-Clause License](LICENSE).

To install the plugin, open the RuneLite client and search for '**Visual NPC Dialogue**' in the Plugin Hub. \
For more information about installing plugins, see the [RuneLite wiki](https://github.com/runelite/runelite/wiki/Information-about-the-Plugin-Hub).
