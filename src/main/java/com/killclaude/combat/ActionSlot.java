package com.killclaude.combat;

/** Player action slots (COMBAT_AND_ITEMS §2). Ordinals are sent over the network; append only. */
public enum ActionSlot {
    PRIMARY, SECONDARY, ABILITY, TOOL, MOVEMENT
}
