package com.killclaude.world.shop;

/** Whoever stands behind a counter, and hears what happens at it. */
public interface Vendor {
    void bought();

    /** @param missing how many Tokens they are short */
    void tooPoor(int missing);

    void alreadyHad();
}
