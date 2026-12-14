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
    /** Highest priority first, the first category wins an overlap */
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
         * @return category matched, null for plain text
         */
        public Category getCategory() {
            return category;
        }
    }

    // Ignore names shorter than this, e.g. "Ox"
    static final int MIN_NAME_LENGTH = 3;

    private static final String BOUNDARY_BEFORE = "(?<![\\p{L}\\p{N}])";
    private static final String BOUNDARY_AFTER = "(?![\\p{L}\\p{N}])";
    // Include a trailing possessive, e.g. "Daimon's Crater"
    private static final String POSSESSIVE = "(?:['’]s)?";
    // Capitalised word, e.g. "Varrock" or "Ak-Haranu", not "HELLO"
    // Matches shorter than MIN_NAME_LENGTH are dropped
    private static final String CAPITALISED_WORD = "\\p{Lu}\\p{Ll}+(?:-\\p{L}+)*" + POSSESSIVE;
    private static final Pattern CAPITALISED_RUN = Pattern.compile(
        BOUNDARY_BEFORE + CAPITALISED_WORD + "(?: " + CAPITALISED_WORD + ")*" + BOUNDARY_AFTER);

    // Text between asterisks, e.g. *hic*
    // The asterisks can't touch spaces so "5 * 3 * 2" isn't one
    private static final Pattern STAGE_DIRECTION = Pattern.compile(
        BOUNDARY_BEFORE + "\\*(?![\\s*])[^*]*[^*\\s]\\*" + BOUNDARY_AFTER);

    // Characters that end a sentence, * ends a stage direction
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
     * Split text into segments, without other names
     * @see #segment(String, Collection, Collection, boolean)
     */
    public static List<Segment> segment(String text, Collection<String> npcNames, Collection<String> itemNames) {
        return segment(text, npcNames, itemNames, false);
    }

    /**
     * Split text into plain and highlighted segments
     * NPC names match exact case, item names match any case
     * Other names are capitalised words mid sentence and *stage directions*, at the start of a sentence only 2+ words count
     * Overlaps go to stage directions, then NPCs, then items, then other names
     * @param text Dialogue text without colour tags
     * @param npcNames NPC names to look for
     * @param itemNames Item names to look for
     * @param otherNames Whether to look for other names
     * @return segments in order, joined they give back the text
     */
    public static List<Segment> segment(String text, Collection<String> npcNames, Collection<String> itemNames, boolean otherNames) {
        List<Match> candidates = new ArrayList<>();
        // Stage directions first so they win over names inside them
        if (otherNames) {
            collectStageDirections(text, candidates);
        }
        collect(text, npcNames, Category.NPC, 0, candidates);
        collect(text, itemNames, Category.ITEM, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE, candidates);
        if (otherNames) {
            collectCapitalisedNames(text, candidates);
        }

        // Candidates are in priority order, so keep the first of any overlap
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

        // Longest first so "Duke Horacio" matches before "Duke"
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
     * Whether the word at index starts a sentence or quote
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
