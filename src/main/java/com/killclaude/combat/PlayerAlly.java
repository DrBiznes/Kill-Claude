package com.killclaude.combat;

/**
 * Marks an entity that fights on the players' side (companions, COMBAT §2.3b). Player attacks never
 * target one ({@code KitTargeting.isValidTarget}), and companions never pick one as a target.
 */
public interface PlayerAlly {}
