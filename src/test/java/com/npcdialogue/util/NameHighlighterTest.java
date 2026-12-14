package com.npcdialogue.util;

import com.npcdialogue.util.NameHighlighter.Category;
import com.npcdialogue.util.NameHighlighter.Segment;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

public class NameHighlighterTest {
    private static final List<String> NONE = Collections.emptyList();

    /** Renders segments as "text" for plain and "[CATEGORY:text]" for matches */
    private static List<String> describe(List<Segment> segments) {
        return segments.stream()
            .map(s -> s.getCategory() == null ? s.getText() : "[" + s.getCategory() + ":" + s.getText() + "]")
            .collect(Collectors.toList());
    }

    @Test
    public void noNamesGivesOnePlainSegment() {
        assertEquals(Collections.singletonList("Hello there"), describe(NameHighlighter.segment("Hello there", NONE, NONE)));
    }

    @Test
    public void npcNamesMatchCaseExactly() {
        assertEquals(
            Arrays.asList("Speak to ", "[NPC:Aubury]", " now"),
            describe(NameHighlighter.segment("Speak to Aubury now", Collections.singletonList("Aubury"), NONE))
        );
        assertEquals(
            Collections.singletonList("Speak to aubury now"),
            describe(NameHighlighter.segment("Speak to aubury now", Collections.singletonList("Aubury"), NONE))
        );
    }

    @Test
    public void itemNamesMatchAnyCaseAndKeepTheTextAsWritten() {
        assertEquals(
            Arrays.asList("Bring the ", "[ITEM:rune essence]", "."),
            describe(NameHighlighter.segment("Bring the rune essence.", NONE, Collections.singletonList("Rune essence")))
        );
    }

    @Test
    public void longestNameWins() {
        assertEquals(
            Arrays.asList("[NPC:Duke Horacio]", " is here"),
            describe(NameHighlighter.segment("Duke Horacio is here", Arrays.asList("Duke", "Duke Horacio"), NONE))
        );
    }

    @Test
    public void onlyWholeWordsMatch() {
        assertEquals(
            Collections.singletonList("Alexander drank"),
            describe(NameHighlighter.segment("Alexander drank", NONE, Collections.singletonList("Ale")))
        );
    }

    @Test
    public void possessiveIsPartOfTheName() {
        assertEquals(
            Arrays.asList("[NPC:Aubury's]", " shop"),
            describe(NameHighlighter.segment("Aubury's shop", Collections.singletonList("Aubury"), NONE))
        );
    }

    @Test
    public void npcWinsOverlapWithItem() {
        assertEquals(
            Arrays.asList("the ", "[NPC:Iron Man]"),
            describe(NameHighlighter.segment("the Iron Man", Collections.singletonList("Iron Man"), Collections.singletonList("Iron")))
        );
    }

    @Test
    public void shortNamesAreIgnored() {
        assertEquals(
            Collections.singletonList("The Ox ran"),
            describe(NameHighlighter.segment("The Ox ran", Collections.singletonList("Ox"), NONE))
        );
    }

    @Test
    public void otherNamesAreOffUnlessAsked() {
        assertEquals(
            Collections.singletonList("Go to Varrock now"),
            describe(NameHighlighter.segment("Go to Varrock now", NONE, NONE))
        );
    }

    @Test
    public void otherNamesMatchCapitalisedWordsMidSentence() {
        assertEquals(
            Arrays.asList("Go to ", "[OTHER:Varrock]", " and find ", "[OTHER:Ak-Haranu]", "."),
            describe(NameHighlighter.segment("Go to Varrock and find Ak-Haranu.", NONE, NONE, true))
        );
    }

    @Test
    public void otherNamesSkipASingleWordAtTheStartOfASentence() {
        assertEquals(
            Arrays.asList("Varrock is big. Go to ", "[OTHER:Lumbridge]", "."),
            describe(NameHighlighter.segment("Varrock is big. Go to Lumbridge.", NONE, NONE, true))
        );
    }

    @Test
    public void otherNamesKeepARunOfWordsAtTheStartOfASentence() {
        assertEquals(
            Arrays.asList("[OTHER:Duke Horacio]", " is here."),
            describe(NameHighlighter.segment("Duke Horacio is here.", NONE, NONE, true))
        );
    }

    @Test
    public void otherNamesSkipWordsAfterAnOpeningQuote() {
        assertEquals(
            Collections.singletonList("He said \"Hello there.\""),
            describe(NameHighlighter.segment("He said \"Hello there.\"", NONE, NONE, true))
        );
    }

    @Test
    public void otherNamesIgnoreShoutingAndShortWords() {
        assertEquals(
            Collections.singletonList("Say HELLO to Al"),
            describe(NameHighlighter.segment("Say HELLO to Al", NONE, NONE, true))
        );
    }

    @Test
    public void otherNamesYieldToNpcsAndItems() {
        assertEquals(
            Arrays.asList("Ask ", "[NPC:Aubury]", " about ", "[ITEM:Rune essence]"),
            describe(NameHighlighter.segment("Ask Aubury about Rune essence", Collections.singletonList("Aubury"),
                Collections.singletonList("rune essence"), true))
        );
    }

    @Test
    public void otherNamesIncludeAPossessive() {
        assertEquals(
            Arrays.asList("Go to ", "[OTHER:Aubury's]", " shop"),
            describe(NameHighlighter.segment("Go to Aubury's shop", NONE, NONE, true))
        );
    }

    @Test
    public void possessiveStaysInsideARunOfWords() {
        assertEquals(
            Arrays.asList("Meet me in ", "[OTHER:Daimon's Crater]", " if you would like"),
            describe(NameHighlighter.segment("Meet me in Daimon's Crater if you would like", NONE, NONE, true))
        );
        assertEquals(
            Arrays.asList("Meet me in ", "[OTHER:Daimon’s Crater]", " if you would like"),
            describe(NameHighlighter.segment("Meet me in Daimon’s Crater if you would like", NONE, NONE, true))
        );
    }

    @Test
    public void stageDirectionsBetweenAsterisksAreOtherNames() {
        assertEquals(
            Arrays.asList("Got any ", "[OTHER:*hic*]", " wine?"),
            describe(NameHighlighter.segment("Got any *hic* wine?", NONE, NONE, true))
        );
        assertEquals(
            Arrays.asList("[OTHER:*cough*]", " well ", "[OTHER:*sigh*]"),
            describe(NameHighlighter.segment("*cough* well *sigh*", NONE, NONE, true))
        );
    }

    @Test
    public void stageDirectionsHoldTheNamesInsideThem() {
        assertEquals(
            Arrays.asList("[OTHER:*waves at Aubury*]", " Hello"),
            describe(NameHighlighter.segment("*waves at Aubury* Hello", Collections.singletonList("Aubury"), NONE, true))
        );
    }

    @Test
    public void stageDirectionsAreOffUnlessOtherNamesAre() {
        assertEquals(
            Collections.singletonList("Got any *hic* wine?"),
            describe(NameHighlighter.segment("Got any *hic* wine?", NONE, NONE, false))
        );
    }

    @Test
    public void asterisksAroundSpacesAreNotAStageDirection() {
        assertEquals(
            Collections.singletonList("That is 5 * 3 * 2"),
            describe(NameHighlighter.segment("That is 5 * 3 * 2", NONE, NONE, true))
        );
    }

    @Test
    public void aCapitalAfterAStageDirectionStartsASentence() {
        assertEquals(
            Arrays.asList("[OTHER:*hic*]", " Hello there"),
            describe(NameHighlighter.segment("*hic* Hello there", NONE, NONE, true))
        );
    }

    @Test
    public void segmentsJoinBackToTheOriginalText() {
        String text = "Bring Aubury some rune essence, and tell Aubury I said hi.";
        String joined = NameHighlighter.segment(text, Collections.singletonList("Aubury"), Collections.singletonList("rune essence"))
            .stream().map(Segment::getText).collect(Collectors.joining());
        assertEquals(text, joined);
        assertEquals(Category.NPC, NameHighlighter.segment(text, Collections.singletonList("Aubury"), NONE).get(1).getCategory());
    }
}
