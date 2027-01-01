package com.killclaude.combat.melee.kit;

import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.Special;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.Deed;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Everything about one melee weapon that lives in a file of its own. A subclass marked {@link KitWeapon} is registered as an item, can drop,
 * is told to the director, has a playground button and is tested, with no other line written anywhere. Its texts go in
 * {@code lang/en_us/melee/<id>.json}, its model comes from {@code art/items/melee/<id>.py}. Common to both sides: no client classes here.
 */
public abstract class MeleeWeapon {
    /** What earns it (docs/UNLOCKS.md). */
    public record Earn(Deed deed, int times) {}

    /** The magic seen on the blade while it is held. */
    public enum Motes { RISE, DRIP, GATHER }

    /** @param blade points along the middle of the blade, in the model's pixels, from its foot to its tip: x, y, z each */
    public record Aura(Palette palette, float width, Motes motes, int count, float[]... blade) {}

    /** The item's id: lower case and _. Never with {@code _and_} or {@code _for_} in it: the director's trades are written with those. */
    public abstract String id();

    public abstract Tier tier();

    public abstract Family family();

    /** The hits LMB goes through. */
    public abstract Chain chain();

    /** What RMB does. Asked once. */
    public abstract Special special();

    /** What it is, for whoever chooses between items (docs/TIERS.md §6a). Melee comes by itself. */
    public abstract Set<BuildTag> tags();

    /** One sentence for the director ({@code ai/Facts}): what it is and what it does, without numbers. */
    public abstract String fact();

    /** The colours of its swings and its skill. */
    public Palette palette() {
        return tier() == Tier.COMMON ? Palette.STEEL : Palette.TEAL;
    }

    /** The drawing of its plain swing, while it is Common. */
    public Swipe swipe() {
        return Swipe.of(family());
    }

    /**
     * For each text of the item card that holds numbers, the numbers the code uses, in the order the text says them:
     * {@code "desc"}, {@code "more"} and, for a Legendary, {@code "big"}. A test reads them.
     */
    public abstract Map<String, double[]> numbers();

    /** Drawings its effects use, by name. */
    public Map<String, PixelArt> art() {
        return Map.of();
    }

    public @Nullable Aura aura() {
        return null;
    }

    /** Null: it can turn up from the first run on. A Legendary has to be earned. */
    public @Nullable Earn earn() {
        return null;
    }

    /** A second one in the other hand while that is empty, its model {@code item/<id>_off}. */
    public boolean twin() {
        return false;
    }

    /** False for a skill that hurts nobody by itself, such as one that only guards. Tests ask. */
    public boolean skillDealsDamage() {
        return true;
    }

    /** True for a weapon worn on both fists: a second one is drawn in the other hand as long as that is empty. */
    public boolean pair() {
        return false;
    }

    /** Draws a hit of the chain itself, in place of the usual crescent or thrust: a whip does. @return whether it did */
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        return false;
    }

    @Override
    public final String toString() {
        return id();
    }
}
