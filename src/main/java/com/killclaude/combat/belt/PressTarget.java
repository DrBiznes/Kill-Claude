package com.killclaude.combat.belt;

/** An enemy that a press does something special to. Told before it takes the damage. */
public interface PressTarget {
    void onPress();
}
