package dev.tmoa.health.rules;

/** What covers a wound. A better one leaks less and stays clean for longer, see {@link Tuning}. */
public enum Dressing {
    NONE, RAG, BANDAGE, STERILE;

    /** The place in this list is saved with the wound, so new ones belong at the end. */
    public static final Dressing[] ALL = values();
}
