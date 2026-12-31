package com.killclaude.combat.melee.kit;

/**
 * The three flat colours of an effect, light to dark (docs/MAGIC.md §4). No enemy orange and no parry purple (COMBAT §1). STEEL is for a weapon
 * without magic; TEAL is the players' own.
 */
public enum Palette {
    STEEL(0xFFFFFF, 0xC3CFD8, 0x55646F),
    TEAL(0xDFFFFA, 0x2CF5DE, 0x0787A0),
    EMBER(0xFFF7CC, 0xFFC93A, 0xDE3F1B),
    FROST(0xFFFFFF, 0xA8E6FF, 0x3C86DC),
    STORM(0xFFFFFF, 0x8FD8FF, 0x2456B8),
    BLOOD(0xFFD9D9, 0xD8303A, 0x640A16),
    VENOM(0xEFFFC8, 0x8EDB4F, 0x2A6B2C),
    GOLD(0xFFFBE0, 0xF2C94C, 0x8A5A12),
    NIGHT(0xF6F8FC, 0xB4BECC, 0x0B0E15),
    VOID(0xFFE6F2, 0xFF5CA6, 0x7D0D46),
    EARTH(0xFFF6DE, 0xD8C08A, 0x57493A),
    LEAF(0x8EDB4F, 0x4E9A3A, 0x1E4A1F),
    /** White petals, a yellow middle and a green stalk: the Daisy Chain. */
    DAISY(0xFFFFFF, 0xFFE23D, 0x2F8F3A);

    public final int core, body, edge;

    Palette(int core, int body, int edge) {
        this.core = core;
        this.body = body;
        this.edge = edge;
    }
}
