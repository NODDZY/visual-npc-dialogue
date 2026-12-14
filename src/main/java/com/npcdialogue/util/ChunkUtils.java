package com.npcdialogue.util;

import com.npcdialogue.model.Chunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ChunkUtils {
    // Chunks need at least this many words, shorter ones merge into a neighbour
    static final int MIN_WORDS = 3;
    // Penalty weight for a piece going over the max length
    private static final double OVERFLOW_WEIGHT = 10;

    // Whitespace after sentence-ending punctuation
    private static final Pattern SENTENCE_BREAK = Pattern.compile("(?<=[.!?…])\\s+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private ChunkUtils() {}

    /**
     * Split text into chunks on sentence ends, then on words if a sentence is too long
     * A chunk can run over the max length to avoid chunks under {@link #MIN_WORDS} words
     * @param text Text to split
     * @param maxLength Max characters per chunk, 0 to disable splitting
     * @return chunk text, empty if there is no text
     */
    public static List<String> chunk(String text, int maxLength) {
        return split(text, maxLength).stream().map(Chunk::getText).collect(Collectors.toList());
    }

    /**
     * Same as {@link #chunk(String, int)} but flags chunks that end part way through a sentence
     * @return chunks, empty if there is no text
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
     * How long a chunk should show for
     * @param chunk Chunk being shown
     * @param timePerWord Client ticks each word adds
     * @param minCycles Minimum client ticks to show for
     * @return client ticks to show the chunk for
     */
    public static int durationCycles(String chunk, int timePerWord, int minCycles) {
        return Math.max(minCycles, wordCount(chunk) * timePerWord);
    }

    /**
     * Split a long sentence into even pieces on word boundaries, e.g. 100 chars splits ~50/50 rather than 80/20
     * Uses the fewest pieces that fit the max length, each with at least {@link #MIN_WORDS} words
     */
    private static List<String> splitWords(String sentence, int maxLength) {
        String[] words = WHITESPACE.split(sentence);
        int count = words.length;
        int pieces = Math.min(greedyPieceCount(words, maxLength), count / MIN_WORDS);
        if (pieces <= 1) {
            return Collections.singletonList(String.join(" ", words));
        }

        // Characters taken by the words before index i, including spaces
        int[] lengthBefore = new int[count + 1];
        for (int i = 0; i < count; i++) {
            lengthBefore[i + 1] = lengthBefore[i] + words[i].length() + 1;
        }
        double ideal = (lengthBefore[count] - 1) / (double) pieces;

        // cost[p][j] is the best cost of splitting the first j words into p pieces
        // start[p][j] is the index the last of those pieces starts at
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
     * How many pieces are needed filling each up to the max length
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
     * Merge chunks under the minimum words into the previous chunk, or the next for the first
     * A merged chunk keeps the split flag of its later half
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
