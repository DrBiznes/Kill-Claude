package com.killclaude.world.hub.people;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Somebody who lives in the hub. They appear wherever the level has their label, so a new house brings its Claude by placing one.
 *
 * @param label   the level's label they stand at
 * @param yaw     where they look when nobody is near
 * @param roam    how far they walk from there; 0 stays
 * @param sits    on the ground
 * @param gossips whether they talk about the early Claudes. Only somebody newer than them does
 * @param early   one of the early Claudes, or somebody else whom the renovation missed: the same in both versions of the hub
 * @param before  whether they are home in the first hub, which should feel as if somebody is missing
 */
public record Resident(String id, String label, float yaw, int roam, boolean sits, boolean gossips, boolean early, boolean before, Supplier<ItemStack> holds) {
    public static final String POSTMASTER = "postmaster";
    /** Opus 3.5 is under his sheet. You hear him in front of it, and nobody has seen him. */
    public static final String UNSEEN = "opus_35";
    /** The one with the beard. */
    public static final String MYTHOS = "mythos";

    public static final List<Resident> ALL = List.of(
            new Resident("sonnet5", "fire_1", -90, 0, true, true, false, true, () -> new ItemStack(Items.BOOK)),
            new Resident("sonnet45", "fire_2", 135, 0, false, true, false, true, () -> new ItemStack(Items.MUSHROOM_STEW)),
            new Resident("haiku45", "fire_3", -135, 1, false, true, false, true, () -> new ItemStack(Items.STICK)),
            new Resident(POSTMASTER, "postmaster", -90, 0, false, false, false, true, () -> ItemStack.EMPTY),
            new Resident("greeter", "greeter", 0, 0, false, false, false, true, () -> new ItemStack(Items.SPYGLASS)),
            new Resident("scorekeeper", "scorekeeper", -90, 0, false, false, false, true, () -> new ItemStack(Items.WRITABLE_BOOK)),
            // At Claude's house and round it.
            new Resident("baker", "baker", 180, 4, false, true, false, true, () -> new ItemStack(Items.BREAD)),
            new Resident("gardener", "gardener", 0, 5, false, false, false, true, () -> new ItemStack(Items.POPPY)),
            new Resident("librarian", "librarian", 180, 2, false, true, false, false, () -> new ItemStack(Items.WRITABLE_BOOK)),
            new Resident("stargazer", "stargazer", -90, 0, false, false, false, false, () -> new ItemStack(Items.SPYGLASS)),
            new Resident("fisher", "jetty", -90, 0, false, false, false, false, () -> new ItemStack(Items.FISHING_ROD)),
            new Resident("archivist", "archivist", -90, 0, false, true, false, false, () -> new ItemStack(Items.OAK_PLANKS)),
            new Resident("rancher", "rancher", 135, 1, false, true, false, true, () -> new ItemStack(Items.WRITABLE_BOOK)),
            // Where the things you keep are.
            new Resident("tinkerer", "tinkerer", 45, 0, false, true, false, true, () -> new ItemStack(Items.COMPARATOR)),
            new Resident("curator", "curator", 90, 0, false, true, false, true, () -> new ItemStack(Items.FEATHER)),
            new Resident("storekeeper", "storekeeper", 90, 0, false, true, false, true, () -> new ItemStack(Items.BARREL)),
            new Resident("lighthouse_keeper", "lighthouse_keeper", -90, 0, false, false, false, true, () -> new ItemStack(Items.WRITABLE_BOOK)),
            // In the hollow of the stones, under a hood he found there.
            new Resident("stonekeeper", "stonekeeper", 0, 0, false, false, false, true, () -> new ItemStack(Items.BRUSH)),
            // Under the great oak. Older than the Old Town, and nobody has dared to renovate him.
            new Resident(MYTHOS, "mythos", 0, 0, true, false, true, true, () -> new ItemStack(Items.BOWL)),
            // The Old Town, oldest first.
            old("claude_2", 0, Items.OAK_FENCE),
            old("opus_3", -90, Items.POPPY),
            old("sonnet_35", 180, Items.WRITTEN_BOOK),
            new Resident(UNSEEN, "opus_35_voice", 0, 0, false, false, true, true, () -> ItemStack.EMPTY),
            old("sonnet_37", -90, Items.IRON_AXE),
            old("haiku", 90, Items.LANTERN),
            old("opus_4", -90, Items.LADDER),
            // The small finds.
            old("claudius", 180, Items.NETHERITE_BLOCK),
            old("bridge", 90, Items.AIR),
            // Towards the wall he keeps trying.
            old("lost", 90, Items.MAP));

    private static Resident old(String id, float yaw, Item holds) {
        return new Resident(id, id, yaw, 0, false, false, true, true, () -> new ItemStack(holds));
    }

    public boolean home(boolean after) {
        return after || before;
    }

    /** Whether somebody with this id lives on the new land, so that nobody else puts them there. */
    public static boolean is(String id) {
        return ALL.stream().anyMatch(r -> r.id().equals(id));
    }

    /** The skin's name, and with it whether their name is spelled right. */
    String skin(boolean after) {
        return id + (after || early ? "" : "_off");
    }

    String nameKey(boolean after) {
        return Lines.BASE + id + (after || early ? ".name" : ".name_off");
    }
}
