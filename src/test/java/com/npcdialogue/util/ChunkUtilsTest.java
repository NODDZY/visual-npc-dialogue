package com.npcdialogue.util;

import com.npcdialogue.model.Chunk;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ChunkUtilsTest {
    @Test
    public void nullAndBlankGiveNoChunks() {
        assertEquals(Collections.emptyList(), ChunkUtils.chunk(null, 40));
        assertEquals(Collections.emptyList(), ChunkUtils.chunk("", 40));
        assertEquals(Collections.emptyList(), ChunkUtils.chunk("   ", 40));
    }

    @Test
    public void zeroMaxLengthIsSingleChunk() {
        assertEquals(Collections.singletonList("Hello. How are you?"), ChunkUtils.chunk("Hello. How are you?", 0));
    }

    @Test
    public void splitsOnSentenceEnds() {
        assertEquals(
            Arrays.asList("Hello there my friend.", "How are you doing today?", "I am fine."),
            ChunkUtils.chunk("Hello there my friend. How are you doing today? I am fine.", 25)
        );
    }

    @Test
    public void mergesShortSentencesWithinMax() {
        assertEquals(Collections.singletonList("Hi. Yes. Okay then."), ChunkUtils.chunk("Hi. Yes. Okay then.", 40));
    }

    @Test
    public void shortSentenceIsMergedIntoPreviousChunk() {
        assertEquals(
            Arrays.asList("Hello there my friend.", "How are you doing today? Fine!"),
            ChunkUtils.chunk("Hello there my friend. How are you doing today? Fine!", 25)
        );
    }

    @Test
    public void shortFirstSentenceIsMergedIntoNextChunk() {
        assertEquals(
            Arrays.asList("Hi. How are you doing today?", "I am fine thanks."),
            ChunkUtils.chunk("Hi. How are you doing today? I am fine thanks.", 25)
        );
    }

    @Test
    public void ellipsisStaysAttached() {
        assertEquals(
            Arrays.asList("Wait for me...", "What is that?", "Truly amazing stuff…"),
            ChunkUtils.chunk("Wait for me... What is that? Truly amazing stuff…", 18)
        );
    }

    @Test
    public void longSentenceSplitsOnWords() {
        assertEquals(
            Arrays.asList("one two three", "four five six", "seven eight nine"),
            ChunkUtils.chunk("one two three four five six seven eight nine", 15)
        );
    }

    @Test
    public void longSentenceIsBalancedRatherThanFilledGreedily() {
        // 14 four-letter words are 69 characters. Filling greedily to 40 would give 8 words then 6, so aim for 7 and 7
        assertEquals(
            Arrays.asList("fine good nice kind wise calm cool", "dull easy fast gold hard idle just"),
            ChunkUtils.chunk("fine good nice kind wise calm cool dull easy fast gold hard idle just", 40)
        );
    }

    @Test
    public void everyBalancedPieceKeepsTheMinimumWords() {
        String text = "aaa bbb ccc ddd eee fff ggg hhh iii jjj";
        List<String> chunks = ChunkUtils.chunk(text, 15);

        assertEquals(3, chunks.size());
        for (String chunk : chunks) {
            assertTrue(chunk, chunk.split(" ").length >= ChunkUtils.MIN_WORDS);
        }
        assertEquals(text, String.join(" ", chunks));
    }

    @Test
    public void fewWordsMeansFewerPiecesRatherThanADanglingOne() {
        // Three pieces would leave one under 3 words, so two even ones, even though both run over the maximum
        assertEquals(
            Arrays.asList("one two three four", "five six seven eight"),
            ChunkUtils.chunk("one two three four five six seven eight", 15)
        );
    }

    private static List<Boolean> splitFlags(String text, int maxLength) {
        return ChunkUtils.split(text, maxLength).stream().map(Chunk::isSplitSentence).collect(Collectors.toList());
    }

    @Test
    public void chunksBetweenSentencesAreNotMarkedAsSplit() {
        assertEquals(
            Arrays.asList(false, false, false),
            splitFlags("Hello there my friend. How are you doing today? I am fine.", 25)
        );
    }

    @Test
    public void aSentenceCutInHalfIsMarkedAtTheBreakOnly() {
        assertEquals(
            Arrays.asList(true, false),
            splitFlags("fine good nice kind wise calm cool dull easy fast gold hard idle just", 40)
        );
    }

    @Test
    public void aSentenceCutIntoThreeIsMarkedAtBothBreaks() {
        assertEquals(
            Arrays.asList(true, true, false),
            splitFlags("one two three four five six seven eight nine", 15)
        );
    }

    @Test
    public void sentenceBreaksAndSplitSentencesCanMix() {
        assertEquals(
            Arrays.asList("Short one here.", "fine good nice kind wise calm cool", "dull easy fast gold hard idle just"),
            ChunkUtils.chunk("Short one here. fine good nice kind wise calm cool dull easy fast gold hard idle just", 40)
        );
        assertEquals(
            Arrays.asList(false, true, false),
            splitFlags("Short one here. fine good nice kind wise calm cool dull easy fast gold hard idle just", 40)
        );
    }

    @Test
    public void aMergedChunkIsMarkedOnlyIfItsLaterHalfWas() {
        // "Hi." is merged forwards into the first piece of the cut sentence, which is still cut at its end
        assertEquals(
            Arrays.asList(true, false),
            splitFlags("Hi. fine good nice kind wise calm cool dull easy fast gold hard idle just", 40)
        );
    }

    @Test
    public void unsplitTextIsNotMarked() {
        assertEquals(Collections.singletonList(false), splitFlags("Hello. How are you?", 0));
    }

    @Test
    public void textUnderMinimumWordsIsNeverSplit() {
        assertEquals(Collections.singletonList("Yes. Truly."), ChunkUtils.chunk("Yes. Truly.", 4));
    }

    @Test
    public void longWordStaysIntact() {
        assertEquals(Collections.singletonList("abcdefghij"), ChunkUtils.chunk("abcdefghij", 4));
    }

    @Test
    public void durationUsesWordsAndMinimum() {
        assertEquals(45, ChunkUtils.durationCycles("one two three", 15, 30));
        assertEquals(100, ChunkUtils.durationCycles("hi", 15, 100));
    }
}
