package com.npcdialogue.util;

import com.npcdialogue.model.Chunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChunkUtils {
    // A chunk with fewer words than this is merged into a neighbour rather than shown alone
    static final int MIN_WORDS = 3;
    // How much worse a piece running over the maximum is than one that is merely off balance
    private static final double OVERFLOW_WEIGHT = 10;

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
     * @return Ordered chunk text, empty if there is no text
     */
    public static List<String> chunk(String text, int maxLength) {
        return split(text, maxLength).stream().map(Chunk::getText).collect(Collectors.toList());
    }

    /**
     * Like {@link #chunk(String, int)}, but also says which chunks end part way through a sentence
     * @return Ordered chunks, empty if there is no text
     */
    public static List<Chunk> split(String text, int maxLength) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String trimmed = text.trim();
        if (maxLength <= 0) {
            return Collections.singletonList(new Chunk(trimmed, false));
        }

        List<Chunk> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String sentence : SENTENCE_BREAK.split(trimmed)) {
            if (sentence.length() > maxLength) {
                flush(current, chunks);

                List<String> pieces = splitWords(sentence, maxLength);
                for (int i = 0; i < pieces.size(); i++) {
                    chunks.add(new Chunk(pieces.get(i), i < pieces.size() - 1));
                }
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
     * Split a long sentence on word boundaries into evenly sized pieces, so 100 characters becomes about 50 and
     * 50 rather than 80 and 20. The number of pieces is the fewest that fit in {@code maxLength}, or fewer if there
     * are not enough words to give every piece {@link #MIN_WORDS}. The breaks are then chosen to keep the pieces
     * as close in length as possible, with a heavy penalty for any piece going over {@code maxLength}.
     */
    private static List<String> splitWords(String sentence, int maxLength) {
        String[] words = WHITESPACE.split(sentence);
        int count = words.length;
        int pieces = Math.min(greedyPieceCount(words, maxLength), count / MIN_WORDS);
        if (pieces <= 1) {
            return Collections.singletonList(String.join(" ", words));
        }

        // lengthBefore[i] is the characters taken by words[0..i) with a space after each
        int[] lengthBefore = new int[count + 1];
        for (int i = 0; i < count; i++) {
            lengthBefore[i + 1] = lengthBefore[i] + words[i].length() + 1;
        }
        double ideal = (lengthBefore[count] - 1) / (double) pieces;

        // cost[p][j] is the best total cost of splitting the first j words into p pieces, and
        // start[p][j] is where the last of those pieces begins
        double[][] cost = new double[pieces + 1][count + 1];
        int[][] start = new int[pieces + 1][count + 1];
        for (double[] row : cost) {
            Arrays.fill(row, Double.MAX_VALUE);
        }
        cost[0][0] = 0;

        for (int p = 1; p <= pieces; p++) {
            for (int end = p * MIN_WORDS; end <= count; end++) {
                for (int from = (p - 1) * MIN_WORDS; from <= end - MIN_WORDS; from++) {
                    if (cost[p - 1][from] == Double.MAX_VALUE) {
                        continue;
                    }

                    int length = lengthBefore[end] - lengthBefore[from] - 1;
                    double deviation = length - ideal;
                    double overflow = Math.max(0, length - maxLength);
                    double total = cost[p - 1][from] + deviation * deviation + OVERFLOW_WEIGHT * overflow * overflow;

                    if (total < cost[p][end]) {
                        cost[p][end] = total;
                        start[p][end] = from;
                    }
                }
            }
        }

        List<String> result = new ArrayList<>();
        int end = count;
        for (int p = pieces; p >= 1; p--) {
            result.add(0, String.join(" ", Arrays.copyOfRange(words, start[p][end], end)));
            end = start[p][end];
        }

        return result;
    }

    /**
     * How many pieces filling each as far as it will go takes, which is the fewest that can fit
     */
    private static int greedyPieceCount(String[] words, int maxLength) {
        int pieces = 1;
        int length = 0;

        for (String word : words) {
            if (length > 0 && length + 1 + word.length() > maxLength) {
                pieces++;
                length = 0;
            }
            length += length == 0 ? word.length() : 1 + word.length();
        }

        return pieces;
    }

    /**
     * Merge any chunk with too few words into the chunk before it, or the one after it for the first chunk.
     * A merged chunk ends where its later half did, so it is split part way through a sentence only if that was.
     */
    private static List<Chunk> mergeShort(List<Chunk> chunks) {
        List<Chunk> merged = new ArrayList<>();

        for (Chunk chunk : chunks) {
            if (!merged.isEmpty() && wordCount(chunk.getText()) < MIN_WORDS) {
                int last = merged.size() - 1;
                merged.set(last, join(merged.get(last), chunk));
            } else {
                merged.add(chunk);
            }
        }

        if (merged.size() > 1 && wordCount(merged.get(0).getText()) < MIN_WORDS) {
            merged.set(1, join(merged.get(0), merged.get(1)));
            merged.remove(0);
        }

        return merged;
    }

    private static Chunk join(Chunk first, Chunk second) {
        return new Chunk(first.getText() + " " + second.getText(), second.isSplitSentence());
    }

    private static int wordCount(String text) {
        String trimmed = text == null ? "" : text.trim();
        return trimmed.isEmpty() ? 0 : WHITESPACE.split(trimmed).length;
    }

    private static void flush(StringBuilder current, List<Chunk> chunks) {
        if (current.length() > 0) {
            chunks.add(new Chunk(current.toString(), false));
            current.setLength(0);
        }
    }
}
