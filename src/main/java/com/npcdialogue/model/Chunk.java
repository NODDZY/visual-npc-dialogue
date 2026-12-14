package com.npcdialogue.model;

import lombok.Value;

/**
 * A piece of dialogue shown on its own
 */
@Value
public class Chunk {
    String text;

    /**
     * Whether the chunk ends part way through a sentence, so the next chunk carries it on
     */
    boolean splitSentence;
}
