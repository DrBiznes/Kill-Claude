package com.killclaude.subagent;

import org.jetbrains.annotations.Nullable;

/** A Subagent, or something one has turned into: the skin and the clothes it is seen in, on every client (docs/SUBAGENTS.md §2b). */
public interface Dressed {
    SubagentSkin skin();

    @Nullable Clothes hat();

    @Nullable Clothes scarf();

    @Nullable Clothes back();

    /** How what it wears is sewn and dyed. */
    ClothesCut cut();
}
