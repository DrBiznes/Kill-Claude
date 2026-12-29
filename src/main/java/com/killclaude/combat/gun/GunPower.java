package com.killclaude.combat.gun;

import com.killclaude.items.Tier;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What a gun's bullets are multiplied by, so that guns keep to the damage of their tier (docs/TIERS.md §2a, the table in
 * docs/m1b/arsenal.md §2d). Iron's Arms' frames are built for another game: emptied and reloaded over and over, they do between 6
 * and 27 damage a second, where our melee weapons do 40 and more. The numbers of our own guns are in {@link OwnTuning} instead.
 */
public final class GunPower {
    private GunPower() {}

    /** A plain frame, so that it does what a Common ranged weapon should: about 28 a second, the reload counted. */
    private static final Map<ResourceLocation, Double> FRAMES = Map.of(
            GunTuning.BLACKPOWDER_REVOLVER, 2.3,
            GunTuning.SIX_SHOOTER, 1.1,
            GunTuning.FLINTLOCK, 2.8,
            GunTuning.MUSKET, 4.6,
            GunTuning.BLUNDERBUSS, 1.0,
            GunTuning.ARQUEBUS, 3.8,
            GunTuning.CLOCKWORK_RIFLE, 1.4);

    /** On top of the frame for a build of each tier. Small steps, because its modifiers are most of what makes it better. */
    private static final double UNCOMMON = 1.1, RARE = 1.2, LEGENDARY = 1.3;

    /** The guns with a signature change their frame's damage or speed themselves, so each has its own number in place of the two above. */
    private static final Map<String, Double> BUILDS = Map.of(
            "hot_path", 1.0,
            "breaking_change", 1.1,
            "full_stop", 2.0,
            "edge_case", 2.2,
            "long_context", 1.9);

    /** For the bullets of this gun. 1 for anything that isn't one of the above. */
    public static double of(ItemStack gun) {
        if (gun == null || gun.isEmpty()) return 1;
        String id = GunBuilds.buildId(gun);
        Double own = id == null ? null : BUILDS.get(id);
        if (own != null) return own;
        GunBuilds.GunBuild build = id == null ? null : GunBuilds.get(id);
        Double frame = FRAMES.get(BuiltInRegistries.ITEM.getKey(gun.getItem()));
        // A gun of our own has its numbers in OwnTuning, and its builds get better by their modifiers alone.
        return frame == null ? 1 : frame * (build == null ? 1 : tier(build.tier()));
    }

    private static double tier(Tier tier) {
        return switch (tier) {
            case COMMON -> 1;
            case UNCOMMON -> UNCOMMON;
            case RARE -> RARE;
            case LEGENDARY -> LEGENDARY;
        };
    }
}
