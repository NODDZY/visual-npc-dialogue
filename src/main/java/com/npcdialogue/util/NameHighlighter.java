package com.npcdialogue.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class NameHighlighter {
    /** In priority order: where matches overlap, the earlier category wins */
    public enum Category { NPC, ITEM, OTHER }

    public static final class Segment {
        private final String text;
        private final Category category;

        private Segment(String text, Category category) {
            this.text = text;
            this.category = category;
        }

        public String getText() {
            return text;
        }

        /**
         * @return What the text matched, or null for plain text
         */
        public Category getCategory() {
            return category;
        }
    }

    // Shorter names are mostly noise, e.g. "Man" or "Ox"
    static final int MIN_NAME_LENGTH = 3;

    private static final String BOUNDARY_BEFORE = "(?<![\\p{L}\\p{N}])";
    private static final String BOUNDARY_AFTER = "(?![\\p{L}\\p{N}])";
    // A trailing possessive is part of the highlight, so "Daimon's Crater" is one name
    private static final String POSSESSIVE = "(?:['’]s)?";
    // A capitalised word such as "Varrock" or "Ak-Haranu", but not "HELLO". Matches under MIN_NAME_LENGTH are dropped.
    private static final String CAPITALISED_WORD = "\\p{Lu}\\p{Ll}+(?:-\\p{L}+)*" + POSSESSIVE;
    private static final Pattern CAPITALISED_RUN = Pattern.compile(
        BOUNDARY_BEFORE + CAPITALISED_WORD + "(?: " + CAPITALISED_WORD + ")*" + BOUNDARY_AFTER);

    // Text between asterisks is a stage direction, such as *hic*. Neither asterisk touches a space, so a lone
    // "5 * 3 * 2" is not one.
    private static final Pattern STAGE_DIRECTION = Pattern.compile(
        BOUNDARY_BEFORE + "\\*(?![\\s*])[^*]*[^*\\s]\\*" + BOUNDARY_AFTER);

    // A stage direction ends like a sentence does, so a capital after one is the start of the next
    private static final String SENTENCE_ENDS = ".!?…*";
    private static final String OPENING_PUNCTUATION = "\"'“‘([";

    private static final class Match {
        private final int start;
        private final int end;
        private final Category category;

        private Match(int start, int end, Category category) {
            this.start = start;
            this.end = end;
            this.category = category;
        }

        private boolean overlaps(Match other) {
            return start < other.end && other.start < end;
        }
    }

    private NameHighlighter() {}

    /**
     * Split text into plain and highlighted segments, without looking for other names
     * @see #segment(String, Collection, Collection, boolean)
     */
    public static List<Segment> segment(String text, Collection<String> npcNames, Collection<String> itemNames) {
        return segment(text, npcNames, itemNames, false);
    }

    /**
     * Split text into plain and highlighted segments. NPC names must match case exactly, as they are proper
     * nouns, whereas item names match any case as dialogue usually writes them in lower case.
     * Other names are capitalised words in the middle of a sentence, which catches places such as Varrock, and
     * stage directions between asterisks such as *hic*. At the start of a sentence every word is capitalised, so
     * only a run of two or more words counts there. A stage direction wins over anything inside it, and
     * otherwise NPCs win over items and items over other names.
     * @param text Dialogue text, without colour tags
     * @param npcNames NPC names to look for
     * @param itemNames Item names to look for
     * @param otherNames Whether to look for other capitalised names
     * @return Segments in order, which joined together give back the text
     */
    public static List<Segment> segment(String text, Collection<String> npcNames, Collection<String> itemNames, boolean otherNames) {
        List<Match> candidates = new ArrayList<>();
        // Stage directions go first so one holds any names inside it as a single block
        if (otherNames) {
            collectStageDirections(text, candidates);
        }
        collect(text, npcNames, Category.NPC, 0, candidates);
        collect(text, itemNames, Category.ITEM, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE, candidates);
        if (otherNames) {
            collectCapitalisedNames(text, candidates);
        }

        // Candidates were gathered in priority order, so the first of any overlapping pair is the one to keep
        List<Match> matches = new ArrayList<>();
        for (Match candidate : candidates) {
            if (matches.stream().noneMatch(candidate::overlaps)) {
                matches.add(candidate);
            }
        }

        if (matches.isEmpty()) {
            return Collections.singletonList(new Segment(text, null));
        }

        matches.sort(Comparator.comparingInt(m -> m.start));

        List<Segment> segments = new ArrayList<>();
        int cursor = 0;
        for (Match match : matches) {
            if (match.start > cursor) {
                segments.add(new Segment(text.substring(cursor, match.start), null));
            }
            segments.add(new Segment(text.substring(match.start, match.end), match.category));
            cursor = match.end;
        }
        if (cursor < text.length()) {
            segments.add(new Segment(text.substring(cursor), null));
        }

        return segments;
    }

    private static void collect(String text, Collection<String> names, Category category, int flags, List<Match> matches) {
        if (names == null) {
            return;
        }

        // Longest first so the regex prefers "Duke Horacio" over "Duke"
        List<String> candidates = names.stream()
            .map(String::trim)
            .filter(name -> name.length() >= MIN_NAME_LENGTH)
            .distinct()
            .sorted((a, b) -> b.length() - a.length())
            .collect(Collectors.toList());
        if (candidates.isEmpty()) {
            return;
        }

        String alternation = candidates.stream().map(Pattern::quote).collect(Collectors.joining("|"));
        Pattern pattern = Pattern.compile(BOUNDARY_BEFORE + "(?:" + alternation + ")" + POSSESSIVE + BOUNDARY_AFTER, flags);

        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            matches.add(new Match(matcher.start(), matcher.end(), category));
        }
    }

    private static void collectStageDirections(String text, List<Match> matches) {
        Matcher matcher = STAGE_DIRECTION.matcher(text);
        while (matcher.find()) {
            matches.add(new Match(matcher.start(), matcher.end(), Category.OTHER));
        }
    }

    private static void collectCapitalisedNames(String text, List<Match> matches) {
        Matcher matcher = CAPITALISED_RUN.matcher(text);
        while (matcher.find()) {
            if (matcher.group().length() < MIN_NAME_LENGTH) {
                continue;
            }

            boolean singleWord = matcher.group().indexOf(' ') < 0;
            if (singleWord && startsSentence(text, matcher.start())) {
                continue;
            }
            matches.add(new Match(matcher.start(), matcher.end(), Category.OTHER));
        }
    }

    /**
     * Whether the index is the first word of a sentence or quotation, looking back past whitespace and
     * opening punctuation
     */
    private static boolean startsSentence(String text, int index) {
        boolean opened = false;
        int i = index - 1;
        while (i >= 0 && (Character.isWhitespace(text.charAt(i)) || OPENING_PUNCTUATION.indexOf(text.charAt(i)) >= 0)) {
            opened |= OPENING_PUNCTUATION.indexOf(text.charAt(i)) >= 0;
            i--;
        }

        return opened || i < 0 || SENTENCE_ENDS.indexOf(text.charAt(i)) >= 0;
    }
}
