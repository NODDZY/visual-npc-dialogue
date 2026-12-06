package com.npcdialogue.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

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
    public void shortFinalPieceTakesWordsFromPreviousPiece() {
        assertEquals(
            Arrays.asList("aaa bbb ccc ddd", "eee fff ggg", "hhh iii jjj"),
            ChunkUtils.chunk("aaa bbb ccc ddd eee fff ggg hhh iii jjj", 15)
        );
    }

    @Test
    public void shortFinalPieceIsMergedWhenPreviousCannotSpare() {
        assertEquals(
            Arrays.asList("one two three", "four five six seven eight"),
            ChunkUtils.chunk("one two three four five six seven eight", 15)
        );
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
