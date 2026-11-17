package com.killclaude.combat;

/**
 * The held item's two inputs: PRIMARY = LMB, SECONDARY = RMB (COMBAT_AND_ITEMS §2). There are no
 * other combat buttons; tools and movement are items or input combos. Sent over the network by name
 * order; append only.
 */
public enum ActionSlot {
    PRIMARY, SECONDARY
}
