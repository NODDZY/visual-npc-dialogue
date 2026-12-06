package com.npcdialogue.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChunkUtils {
    // A chunk with fewer words than this is merged into a neighbour rather than shown alone
    static final int MIN_WORDS = 3;

    // Whitespace following sentence-ending punctuation, including ellipses
    private static final Pattern SENTENCE_BREAK = Pattern.compile("(?<=[.!?…])\\s+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private ChunkUtils() {}

    /**
     * Split text into chunks, breaking on sentence ends first and on words only when a sentence is too long.
     * Chunks are never shorter than {@link #MIN_WORDS} words unless the whole text is, so a chunk may run
     * slightly over {@code maxLength} to avoid leaving words dangling.
     * @param text Text to split
     * @param maxLength Maximum characters per chunk, 0 or less disables splitting
     * @return Ordered chunks, empty if there is no text
     */
    public static List<String> chunk(String text, int maxLength) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String trimmed = text.trim();
        if (maxLength <= 0) {
            return Collections.singletonList(trimmed);
        }

        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String sentence : SENTENCE_BREAK.split(trimmed)) {
            if (sentence.length() > maxLength) {
                flush(current, chunks);
                chunks.addAll(splitWords(sentence, maxLength));
                continue;
            }

            if (current.length() > 0 && current.length() + 1 + sentence.length() > maxLength) {
                flush(current, chunks);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(sentence);
        }

        flush(current, chunks);
        return mergeShort(chunks);
    }

    /**
     * How long a chunk should stay visible
     * @param chunk Chunk being displayed
     * @param timePerWord Client ticks each word is shown for
     * @param minCycles Minimum client ticks to show the chunk for
     * @return Client ticks to display the chunk for
     */
    public static int durationCycles(String chunk, int timePerWord, int minCycles) {
        return Math.max(minCycles, wordCount(chunk) * timePerWord);
    }

    /**
     * Split a long sentence on word boundaries, moving words onto a short final piece so it is not left dangling
     */
    private static List<String> splitWords(String sentence, int maxLength) {
        List<List<String>> pieces = new ArrayList<>();
        List<String> current = new ArrayList<>();
        int length = 0;

        for (String word : WHITESPACE.split(sentence)) {
            if (!current.isEmpty() && length + 1 + word.length() > maxLength) {
                pieces.add(current);
                current = new ArrayList<>();
                length = 0;
            }
            length += current.isEmpty() ? word.length() : 1 + word.length();
            current.add(word);
        }
        pieces.add(current);

        if (pieces.size() > 1) {
            List<String> last = pieces.get(pieces.size() - 1);
            List<String> previous = pieces.get(pieces.size() - 2);

            if (last.size() < MIN_WORDS) {
                if (previous.size() + last.size() >= MIN_WORDS * 2) {
                    while (last.size() < MIN_WORDS) {
                        last.add(0, previous.remove(previous.size() - 1));
                    }
                } else {
                    previous.addAll(last);
                    pieces.remove(pieces.size() - 1);
                }
            }
        }

        return pieces.stream().map(piece -> String.join(" ", piece)).collect(Collectors.toList());
    }

    /**
     * Merge any chunk with too few words into the chunk before it, or the one after it for the first chunk
     */
    private static List<String> mergeShort(List<String> chunks) {
        List<String> merged = new ArrayList<>();

        for (String chunk : chunks) {
            if (!merged.isEmpty() && wordCount(chunk) < MIN_WORDS) {
                int last = merged.size() - 1;
                merged.set(last, merged.get(last) + " " + chunk);
            } else {
                merged.add(chunk);
            }
        }

        if (merged.size() > 1 && wordCount(merged.get(0)) < MIN_WORDS) {
            merged.set(1, merged.get(0) + " " + merged.get(1));
            merged.remove(0);
        }

        return merged;
    }

    private static int wordCount(String text) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? 0 : WHITESPACE.split(trimmed).length;
    }

    private static void flush(StringBuilder current, List<String> chunks) {
        if (current.length() > 0) {
            chunks.add(current.toString());
            current.setLength(0);
        }
    }
}
