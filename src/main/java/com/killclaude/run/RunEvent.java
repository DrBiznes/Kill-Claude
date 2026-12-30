package com.killclaude.run;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.items.PassiveItem;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Something that has just happened in a run. {@link RunEvents} says who hears of it.
 *
 * <p>Only ids and numbers, never a player, an entity or a level, so an event can be kept and read on another thread. A place is
 * the id of a branch, or the map's own for the main area.
 */
public sealed interface RunEvent {
    /**
     * Told before anybody is in it.
     *
     * @param again it goes on from a save
     */
    record Began(boolean again) implements RunEvent {}

    /**
     * @param back  was in this run before
     * @param ghost watches for now
     */
    record Arrived(UUID player, boolean back, boolean ghost) implements RunEvent {}

    /** The connection is gone. They can still come back. */
    record Dropped(UUID player) implements RunEvent {}

    /** Also for the main area, on arriving and on coming out of a branch. */
    record Entered(UUID player, String place) implements RunEvent {}

    /**
     * @param fight   its id in the level, {@link Run#EXAM} for the last one
     * @param players who is standing
     */
    record FightBegan(String place, String fight, boolean boss, Set<UUID> players) implements RunEvent {
        public FightBegan {
            players = Set.copyOf(players);
        }
    }

    /** @param won false if everybody walked away from it. A lost run ends without this */
    record FightOver(String place, String fight, boolean boss, boolean won) implements RunEvent {}

    /** Would have died, but had a second chance. */
    record Spared(UUID player, String place) implements RunEvent {}

    record Down(UUID player, String place) implements RunEvent {}

    record Up(UUID player, String place) implements RunEvent {}

    /** Where a player gets things from. */
    enum Source { SMALL_CHEST, WEAPON_CHEST, MEDICAL_CHEST, LARGE_CHEST, GOLDEN_CHEST, LEVEL_CHEST, BIG_CHEST, SHOP, MEAL, SUPPLY, FINALE, SHRINE }

    /**
     * A player was given something. It may still be in the chest that was opened for it, or lie at their feet.
     *
     * @param spot  the chest's, shelf's or supply spot's id in the level, or empty
     * @param price in Tokens, 0 if it was free
     */
    record Got(UUID player, String place, Source source, String spot, int price, List<Thing> things) implements RunEvent {
        public Got {
            things = List.copyOf(things);
        }
    }

    /** @param id a passive's or a gun build's id, otherwise the item's */
    record Thing(String id, int count) {
        public static Thing of(ItemStack stack) {
            String build = GunBuilds.buildId(stack);
            String id = stack.getItem() instanceof PassiveItem item ? item.passive().id : build != null ? build : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return new Thing(id, stack.getCount());
        }
    }

    /** Why the whole party is given Tokens. */
    enum Pay { BRANCH, BOSS, ROOM, SHRINE, STASH, FISHING, SMILE, CLAUDE, TEST }

    /** @param each what every player gets */
    record Paid(Pay why, int each) implements RunEvent {}

    /** The branch is done. */
    record WoolTaken(String branch, UUID player) implements RunEvent {}

    /** @param count how many are on the monument now */
    record WoolPlaced(String branch, int count, UUID player) implements RunEvent {}

    /** Somebody helped the lost Subagent. @param spot its id in the level */
    record Helped(UUID player, String spot) implements RunEvent {}

    /** The first wool has woken the giant turtle in The Sandbox, and from now on it carries whoever gets on, and the big chest. */
    record TurtleWoke() implements RunEvent {}

    /** Somebody is on its back for the first time. */
    record Rode(UUID player) implements RunEvent {}

    /** The last fight was made harder. @param times how often so far */
    record MountainRaised(int times) implements RunEvent {}

    /** There is no way back. The fight itself may start later. */
    record FinaleBegan() implements RunEvent {}

    /**
     * Always the last one. A {@link Run} is one layer: after {@link Run.Outcome#NEXT} the same run begins its next one, under the
     * same id and with a higher {@link Run#layer}. After {@link Run.Outcome#LEFT} it can go on later.
     */
    record Over(Run.Outcome outcome) implements RunEvent {}
}
