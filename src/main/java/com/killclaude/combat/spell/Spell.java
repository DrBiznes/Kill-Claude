package com.killclaude.combat.spell;

import com.killclaude.KcIds;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * One magic weapon: its basic attack on LMB, its big spell on RMB and every number of both. One file each, in the package of its
 * style, and one line in that style's list ({@code wand/Wands}, {@code staff/Staffs}, {@code tome/Tomes}): the item, the loot,
 * the playground, the director's sentence and the tests all come from there (docs/MAGIC.md §3). Server thread only.
 *
 * <p>One instance serves every player, so what a spell remembers about a caster goes in a map by player.
 */
public abstract class Spell {
    /** The item's id. It never changes: saved runs hold it. */
    public final String id;
    public final Tier tier;

    protected Spell(String id, Tier tier) {
        this.id = id;
        this.tier = tier;
    }

    /** "wand", "staff" or "tome". */
    public abstract String style();

    public final ResourceLocation key() {
        return KcIds.id(id);
    }

    /** What it is, besides magic (docs/TIERS.md §6a). */
    public abstract Set<BuildTag> tags();

    /** Whether it drops. What doesn't still exists by id. */
    public boolean pooled() {
        return true;
    }

    /** What it does, for Claude as the director: a phrase, after its style. Null only for what is not pooled. */
    public String about() {
        return null;
    }

    // --- LMB ------------------------------------------------------------------------------------

    public boolean hasAttack() {
        return true;
    }

    /** Ticks until the next basic attack; ATTACK_SPEED shortens it. */
    public int cooldown() {
        return 0;
    }

    /** One basic attack. The item adds the cooldown, the arm and the ON_CAST trigger. */
    public void attack(ServerPlayer player, ItemStack stack) {}

    /** Whether this basic attack counts as a cast: a stream that attacks five times a second doesn't every time. */
    public boolean counts(ServerPlayer player) {
        return true;
    }

    // --- RMB ------------------------------------------------------------------------------------

    /** Ticks until the big spell is back; COOLDOWN_RATE shortens it. 0 for no big spell. */
    public int recharge() {
        return 0;
    }

    public void big(ServerPlayer player, ItemStack stack) {}

    /** Ticks between the press and the big spell going off, while the caster winds up for all to see. */
    public int windUpTicks() {
        return 0;
    }

    /** Ticks the basic attack waits while the big spell is going. */
    public int bigHolds() {
        return 0;
    }

    // --- what else reads a spell ----------------------------------------------------------------

    /** The kinds of bolt it fires. A bolt's behaviour is found by its id. */
    public List<BoltType> bolts() {
        return List.of();
    }

    /** Damage a second on one enemy by the measure of docs/TIERS.md §2a, big spell counted. */
    public double perSecond() {
        return 0;
    }

    /** How much of its tier's number it is meant to do: {@code TierPower.SEEKING}, {@code TierPower.AREA} or 1. */
    public double share() {
        return 1;
    }

    /** The numbers its tooltip says, in the order it says them, by the line's suffix: "desc", "more", "big". A test compares. */
    public Map<String, double[]> says() {
        return Map.of();
    }

    /** How the playground's self-test casts it. */
    public Demo demo() {
        return new Demo(1, 20, 40);
    }

    /** @param hold ticks LMB is held, @param watch ticks watched after it, @param big ticks watched after RMB */
    public record Demo(int hold, int watch, int big) {}

    /** The measure of TIERS §2a: the basic attack over and over, and the big spell as often as it comes back. */
    protected static double perSecond(double damage, int cooldown, double big, int recharge) {
        return damage * 20 / cooldown + big * 20 / recharge;
    }
}
