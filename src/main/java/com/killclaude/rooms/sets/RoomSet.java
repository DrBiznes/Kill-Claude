package com.killclaude.rooms.sets;

import com.killclaude.rooms.sets.Piece.Strength;
import com.killclaude.rooms.style.Look;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;

/**
 * A themed set: rooms and bosses that belong together. Only these are ever mixed.
 *
 * @param origin    its plot in the run dimension, on section corners. Layouts stay within {@link Layout#WIDE} of it
 * @param first     what comes after the lobby, always: it teaches the twist where nothing can go wrong
 * @param fights    a layout takes {@link #strengths} of these, in any order
 * @param breathers a layout takes one of these, before its last fight
 * @param before    the safe room before the boss
 * @param says      the set in a sentence for the live director, and the two things he may change in a fight
 */
public record RoomSet(String id, Look look, BlockPos origin, Room first, List<Room> fights, List<Room> breathers, Room before, List<Room> bosses, List<Strength> strengths, String says) {
    /** @param build writes it into an empty piece */
    public record Room(String id, Consumer<Piece> build) {}
}
