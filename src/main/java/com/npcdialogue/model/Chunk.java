package com.npcdialogue.model;

import lombok.Value;

/**
 * A piece of a line of dialogue to show on its own
 */
@Value
public class Chunk {
    String text;

    /**
     * Whether a sentence was cut part way through at the end of this chunk, so the next chunk carries it on.
     * False when the chunk ends where a sentence does.
     */
    boolean splitSentence;
}
