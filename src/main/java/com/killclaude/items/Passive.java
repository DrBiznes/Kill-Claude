package com.killclaude.items;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.Move;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.StatSheet.Op;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.spell.SpellItems;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * Every item that works by being carried (COMBAT_AND_ITEMS §2.9, §3). {@link ItemServer} counts the
 * copies in the inventory; what only changes numbers is applied here, what reacts to a trigger is in
 * {@link PassiveTriggers}. What a second copy is worth is the item's {@link Stacking}.
 */
public enum Passive {
    // Passives
    HEADROOM("headroom", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY)),
    LOW_LATENCY("low_latency", Tier.COMMON, Stacking.upTo(20), BuildTag.of(BuildTag.RAPID, BuildTag.GUN, BuildTag.MELEE)),
    /** The plain ones for speed (docs/COMBAT_AND_ITEMS.md §3): legs, and a little of legs and hands both. Low Latency is the one for hands. */
    SHORTCUT("shortcut", Tier.COMMON, Stacking.upTo(3), BuildTag.of(BuildTag.SPEED)),
    TURBO_BUTTON("turbo_button", Tier.COMMON, Stacking.upTo(3.5), BuildTag.of(BuildTag.SPEED, BuildTag.RAPID)),
    AUTOCOMPLETE("autocomplete", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.RAPID)),
    STACK_TRACE("stack_trace", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT)),
    WARM_CACHE("warm_cache", Tier.COMMON, Stacking.upTo(6), BuildTag.of(BuildTag.WAND, BuildTag.AREA)),
    LAZY_LOADING("lazy_loading", Tier.COMMON, Stacking.upTo(20), BuildTag.of(BuildTag.GUN)),
    FINE_TUNE("fine_tune", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.RAPID)),
    AIR_GAP("air_gap", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.TANKY)),
    GRADIENT_DESCENT("gradient_descent", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.AREA)),
    RETRY("retry", Tier.COMMON, Stacking.upTo(5), BuildTag.of(BuildTag.GUN, BuildTag.RAPID, BuildTag.CHANCE)),
    ZERO_SHOT("zero_shot", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.CRIT, BuildTag.HEAVY)),
    /** Works on the player's own client: {@code combat/Momentum}. */
    TAIL_CALL("tail_call", Tier.UNCOMMON, Stacking.upTo(2), BuildTag.of(BuildTag.SPEED, BuildTag.AIR)),
    /** The three moves ({@link #move()}): carrying one is having it. What they do is in {@code combat/weapon/MoveServer} and {@code MoveClient}. */
    DROP_TABLE("drop_table", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.AREA)),
    BOUNCE_BUFFER("bounce_buffer", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.SPEED)),
    SKIP_CONNECTION("skip_connection", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.SPEED, BuildTag.AREA)),
    ATTENTION_HEAD("attention_head", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.TANKY, BuildTag.SPEED)),
    BACKPROP("backprop", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY, BuildTag.MELEE, BuildTag.AREA)),
    /** Opens a whole row of the pack, once: {@link PackRules}. */
    SWAP_SPACE("swap_space", Tier.RARE, Stacking.LINEAR, Set.of()),
    /** Puts chests you haven't opened and shrines nobody has used on the locator bar and the maps: {@code SiteLoot.marks}. Once. */
    SITE_MAP("site_map", Tier.RARE, Stacking.LINEAR, Set.of()),
    /** Each makes one sort of weapon likelier wherever one is rolled: {@code WeaponLoot.pulls}. */
    CLOSE_READING("close_reading", Tier.COMMON, Stacking.upTo(3.6), BuildTag.of(BuildTag.MELEE)),
    BULLET_POINTS("bullet_points", Tier.COMMON, Stacking.upTo(3.6), BuildTag.of(BuildTag.GUN)),
    SPELL_CHECK("spell_check", Tier.COMMON, Stacking.upTo(3.6), BuildTag.of(BuildTag.WAND)),
    // What builds are made of: Procs
    /** Luck itself, and what it does to everything else, is {@link Luck}. */
    LUCKY_SEED("lucky_seed", Tier.UNCOMMON, Stacking.upTo(4), BuildTag.of(BuildTag.CHANCE, BuildTag.CRIT)),
    MEMORY_LEAK("memory_leak", Tier.COMMON, Stacking.upTo(6), BuildTag.of(BuildTag.CHANCE, BuildTag.EFFECT, BuildTag.RAPID)),
    HIGH_CONFIDENCE("high_confidence", Tier.COMMON, Stacking.upTo(8), BuildTag.of(BuildTag.CRIT, BuildTag.CHANCE)),
    POSITIVE_FEEDBACK("positive_feedback", Tier.UNCOMMON, Stacking.upTo(6), BuildTag.of(BuildTag.CRIT, BuildTag.RAPID)),
    BURN_RATE("burn_rate", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.EFFECT, BuildTag.AREA)),
    CHAIN_OF_THOUGHT("chain_of_thought", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.RAPID, BuildTag.AREA)),
    WEBHOOK("webhook", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.RAPID)),
    BUG_REPORT("bug_report", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.EFFECT)),
    SEGFAULT("segfault", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.CRIT, BuildTag.EFFECT, BuildTag.AREA)),
    ORPHAN_PROCESS("orphan_process", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AREA, BuildTag.CHANCE)),
    CASCADING_FAILURE("cascading_failure", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AREA)),
    /** The two bands: one big hit sets off both, and then they rest. */
    WARM_BOOT_BAND("warm_boot_band", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT, BuildTag.AREA)),
    COLD_BOOT_BAND("cold_boot_band", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT)),
    // Legendaries that each make a smaller item much better: Procs, and BroadcastStorm for the lightning
    FAN_OUT("fan_out", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.RAPID)),
    BROADCAST_STORM("broadcast_storm", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AREA, BuildTag.MELEE)),
    BLAST_RADIUS("blast_radius", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AREA, BuildTag.RAPID)),
    CRITICAL_PATH("critical_path", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.CRIT, BuildTag.HEAVY)),
    CHERRY_PICK("cherry_pick", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.CRIT)),
    // What makes the Hotfix better: HotfixPassives
    BACKPORT("backport", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEALING)),
    HOT_RELOAD("hot_reload", Tier.UNCOMMON, Stacking.upTo(4), BuildTag.of(BuildTag.HEALING, BuildTag.GUN, BuildTag.WAND)),
    ROLLBACK("rollback", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEALING, BuildTag.TANKY)),
    // Each is the special of one world's own shop and comes from nowhere else (docs/LOCALS.md §4): Specials
    PRETRAINING("pretraining", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.RAPID)),
    OVERFITTING("overfitting", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.RAPID)),
    FROZEN_WEIGHTS("frozen_weights", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY, BuildTag.HEAVY)),
    TOKEN_LIMIT("token_limit", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.CRIT, BuildTag.CHANCE)),
    REGULARIZATION("regularization", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.RAPID)),
    /** The Frontier's, and not one of Specials': it waits for a hit (PassiveTriggers). */
    QUICK_DRAW("quick_draw", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.GUN)),
    // Staying alive
    CHECKSUM_RING("checksum_ring", Tier.COMMON, Stacking.upTo(4), BuildTag.of(BuildTag.TANKY)),
    RATE_LIMIT_BRACELET("rate_limit_bracelet", Tier.COMMON, Stacking.upTo(1.8), BuildTag.of(BuildTag.TANKY)),
    HEARTBEAT_PENDANT("heartbeat_pendant", Tier.UNCOMMON, Stacking.upTo(5), BuildTag.of(BuildTag.HEALING, BuildTag.TANKY)),
    // What answers a hit: Defences
    ROUNDING_RING("rounding_ring", Tier.COMMON, Stacking.upTo(4), BuildTag.of(BuildTag.TANKY)),
    GRACE_PERIOD("grace_period", Tier.COMMON, Stacking.upTo(2.5), BuildTag.of(BuildTag.TANKY, BuildTag.SPEED)),
    FIREWALL_BRACELET("firewall_bracelet", Tier.UNCOMMON, Stacking.upTo(3), BuildTag.of(BuildTag.TANKY)),
    BACKOFF_ANKLET("backoff_anklet", Tier.UNCOMMON, Stacking.upTo(2.5), BuildTag.of(BuildTag.TANKY, BuildTag.MELEE)),
    CIRCUIT_BREAKER("circuit_breaker", Tier.RARE, Stacking.upTo(2.5), BuildTag.of(BuildTag.TANKY, BuildTag.AREA)),
    FAILOVER_NECKLACE("failover_necklace", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY)),
    // Items 2.0, the first wave (docs/COMBAT_AND_ITEMS.md §3f). Each fills a hole of the builds table; what they do is in Wave.
    OVERHEAT("overheat", Tier.COMMON, Stacking.upTo(6), BuildTag.of(BuildTag.CHANCE, BuildTag.EFFECT, BuildTag.RAPID)),
    FIRST_IMPRESSION("first_impression", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY)),
    STATIC_CHARGE("static_charge", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.RAPID, BuildTag.EFFECT, BuildTag.AREA)),
    FROST_BYTE("frost_byte", Tier.COMMON, Stacking.upTo(4), BuildTag.of(BuildTag.CHANCE, BuildTag.EFFECT, BuildTag.RAPID)),
    HEAP_SPACE("heap_space", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY, BuildTag.MELEE)),
    CHECKPOINT("checkpoint", Tier.COMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEALING)),
    UNIT_TEST("unit_test", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.CRIT, BuildTag.HEALING)),
    MARK_SWEEP("mark_sweep", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.EFFECT, BuildTag.HEALING)),
    PAYLOAD("payload", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AREA)),
    JUMP_TABLE("jump_table", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.AREA)),
    RETURN_CALL("return_call", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.RAPID)),
    LOAD_BALANCER("load_balancer", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.CHANCE, BuildTag.AREA)),
    EXCEPTION_HANDLER("exception_handler", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.TANKY, BuildTag.MELEE)),
    HANG_TIME("hang_time", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.RAPID)),
    // Items 2.0, the second wave (§3f): the triggers nothing used, and the payoffs of shock, frost and the sky. What they do is in Wave2.
    LAST_TOKEN("last_token", Tier.RARE, Stacking.LINEAR, BuildTag.of(BuildTag.GUN, BuildTag.HEAVY)),
    RECURSION("recursion", Tier.RARE, Stacking.upTo(4), BuildTag.of(BuildTag.WAND, BuildTag.CHANCE)),
    FLUSH("flush", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.GUN, BuildTag.AREA)),
    FOLLOW_THROUGH("follow_through", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.MELEE, BuildTag.AREA)),
    THERMAL_THROTTLE("thermal_throttle", Tier.UNCOMMON, Stacking.upTo(2.5), BuildTag.of(BuildTag.EFFECT, BuildTag.TANKY)),
    ROOT_ACCESS("root_access", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY)),
    UNDER_LOAD("under_load", Tier.UNCOMMON, Stacking.LINEAR, BuildTag.of(BuildTag.MELEE, BuildTag.AREA)),
    PACKAGE_MANAGER("package_manager", Tier.RARE, Stacking.LINEAR, Set.of()),
    DEEP_FREEZE("deep_freeze", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.HEAVY, BuildTag.EFFECT)),
    POWER_SURGE("power_surge", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AREA, BuildTag.EFFECT)),
    TERMINAL_VELOCITY("terminal_velocity", Tier.LEGENDARY, Stacking.LINEAR, BuildTag.of(BuildTag.AIR, BuildTag.AREA)),
    DOUBLE_DISPATCH("double_dispatch", Tier.LEGENDARY, Stacking.upTo(5), BuildTag.of(BuildTag.CHANCE, BuildTag.RAPID));

    public final String id;
    public final Tier tier;
    public final Stacking stacking;
    /** Whom it suits. */
    public final Set<BuildTag> tags;
    /** StatSheet and attribute modifier source, and the attack id of the item's own damage. */
    public final ResourceLocation source;

    Passive(String id, Tier tier, Stacking stacking, Set<BuildTag> tags) {
        this.id = id;
        this.tier = tier;
        this.stacking = stacking;
        this.tags = tags;
        this.source = KcIds.id("item/" + id);
    }

    /** What the hits this item makes are, besides an item's (docs/COMBAT_AND_ITEMS.md §3e). What shows a hit, and what asks for a sort of hit, goes by these. */
    public Set<HitTag> hitTags() {
        return switch (this) {
            case CHAIN_OF_THOUGHT, BROADCAST_STORM -> Set.of(HitTag.LIGHTNING);
            case WEBHOOK, ORPHAN_PROCESS, AUTOCOMPLETE -> Set.of(HitTag.BOLT);
            case BLAST_RADIUS, CASCADING_FAILURE, BACKPROP, CIRCUIT_BREAKER, GRADIENT_DESCENT, JUMP_TABLE, FLUSH -> Set.of(HitTag.EXPLOSION);
            case POWER_SURGE -> Set.of(HitTag.LIGHTNING);
            case DEEP_FREEZE -> Set.of(HitTag.COLD);
            case WARM_BOOT_BAND, BURN_RATE, OVERHEAT -> Set.of(HitTag.FIRE);
            case COLD_BOOT_BAND -> Set.of(HitTag.COLD);
            case MEMORY_LEAK, SEGFAULT -> Set.of(HitTag.BLEED);
            default -> Set.of();
        };
    }

    /** The move whoever carries it can do, or null for every other item. */
    public @Nullable Move move() {
        return switch (this) {
            case DROP_TABLE -> Move.SLAM;
            case BOUNCE_BUFFER -> Move.WALL_KICK;
            case SKIP_CONNECTION -> Move.LEAP;
            default -> null;
        };
    }

    /** The sort of weapon it makes likelier, or null for every other item. */
    public com.killclaude.combat.loot.WeaponLoot.@Nullable Kind pulls() {
        return switch (this) {
            case CLOSE_READING -> com.killclaude.combat.loot.WeaponLoot.Kind.MELEE_THROWN;
            case BULLET_POINTS -> com.killclaude.combat.loot.WeaponLoot.Kind.GUN;
            case SPELL_CHECK -> com.killclaude.combat.loot.WeaponLoot.Kind.WAND;
            default -> null;
        };
    }

    /** Sold in one world's own shop and found nowhere else: not in chests, trades or crates. */
    public boolean shopOnly() {
        return switch (this) {
            case PRETRAINING, OVERFITTING, FROZEN_WEIGHTS, TOKEN_LIMIT, REGULARIZATION, QUICK_DRAW -> true;
            default -> false;
        };
    }

    /** The item that gives a move. */
    public static Passive of(Move move) {
        return switch (move) {
            case SLAM -> DROP_TABLE;
            case WALL_KICK -> BOUNCE_BUFFER;
            case LEAP -> SKIP_CONNECTION;
        };
    }

    /** Whether it does anything for what this player carries: some only help a gun or a wand (docs/TIERS.md §3). */
    boolean useful(ServerPlayer player) {
        return switch (this) {
            case LAZY_LOADING, RETRY -> player.getInventory().contains(GunKit::isGun);
            case WARM_CACHE -> player.getInventory().contains(stack -> stack.getItem() instanceof SpellItems.WandItem);
            case FAN_OUT -> ItemServer.count(player, WEBHOOK) + ItemServer.count(player, AUTOCOMPLETE) + ItemServer.count(player, ORPHAN_PROCESS) > 0;
            case BUG_REPORT -> Procs.leavesEffects(player);
            case RETURN_CALL -> ItemServer.count(player, WEBHOOK) + ItemServer.count(player, AUTOCOMPLETE) + ItemServer.count(player, ORPHAN_PROCESS) > 0;
            case LOAD_BALANCER -> ItemServer.count(player, CHAIN_OF_THOUGHT) + ItemServer.count(player, BROADCAST_STORM) + ItemServer.count(player, STATIC_CHARGE) > 0;
            case MARK_SWEEP -> ItemServer.count(player, MEMORY_LEAK) + ItemServer.count(player, SEGFAULT) > 0;
            case LAST_TOKEN, FLUSH -> player.getInventory().contains(GunKit::isGun);
            case RECURSION -> player.getInventory().contains(stack -> stack.getItem() instanceof SpellItems.WandItem);
            // A second one opens nothing.
            case SWAP_SPACE, SITE_MAP -> player.getInventory().countItem(ItemModule.item(this)) == 0;
            default -> true;
        };
    }

    /** How many full-strength copies {@code count} copies are worth. */
    public double strength(int count) {
        return stacking.of(count);
    }

    /** Sets (or, at 0 copies, removes) everything this item changes just by being carried. */
    void apply(ServerPlayer player, int count) {
        StatSheet sheet = Combat.api().stats(player);
        double n = strength(count);
        switch (this) {
            case HEADROOM, LUCKY_SEED, CHERRY_PICK, CRITICAL_PATH, HIGH_CONFIDENCE, CHECKSUM_RING -> numbers(sheet, n);
            case LOW_LATENCY -> {
                numbers(sheet, n);
                gun(player, "fire_rate", n * ItemTuning.LOW_LATENCY_SPEED);
            }
            case SHORTCUT -> {
                numbers(sheet, n);
                legs(player, n * ItemTuning.SHORTCUT_SPEED);
            }
            case TURBO_BUTTON -> {
                numbers(sheet, n);
                gun(player, "fire_rate", n * ItemTuning.TURBO_SPEED);
                legs(player, n * ItemTuning.TURBO_SPEED);
            }
            case LAZY_LOADING -> gun(player, "reload_speed_multiplier", n * ItemTuning.LAZY_LOADING_SPEED);
            // Luck helps here too, but ammo never gets freer than the item's own limit.
            case RETRY -> gun(player, "ammo_consume_chance", -Math.min(stacking.limit() * ItemTuning.RETRY_CHANCE, Luck.chance(n * ItemTuning.RETRY_CHANCE, Luck.of(player))));
            // Applied and removed as the player leaves and touches the ground.
            case AIR_GAP -> sheet.removeModifiers(source);
            case HOT_RELOAD -> {
                if (n == 0) setHot(player, false);
            }
            case POSITIVE_FEEDBACK -> {
                if (n == 0) setFeedback(player, 0, 0);
            }
            case FAILOVER_NECKLACE -> {
                if (n == 0) Defences.shield(player, 0);
            }
            // Applied and removed as they are hurt and healed, leave and touch the ground, kill and wait.
            // Off for now: the next tick sees whether it is on, and with how many copies (ItemServer.scan).
            case EXCEPTION_HANDLER, HANG_TIME, UNDER_LOAD -> setBoost(player, 0, 0);
            case HEAP_SPACE -> {
                if (n == 0) Wave.cache(player, 0);
            }
            // They look at the rest of the build, so Specials works them out again all the time.
            case PRETRAINING, OVERFITTING, FROZEN_WEIGHTS, TOKEN_LIMIT, REGULARIZATION, SWAP_SPACE -> Specials.apply(player, this, n);
            default -> {}
        }
    }

    /** The numbers on the sheet that carrying it alone changes. {@link #apply} puts them on the player's, {@link StatPreview} on a copy. */
    private void numbers(StatSheet sheet, double n) {
        switch (this) {
            case HEADROOM -> stat(sheet, Stat.MAX_HEALTH, Op.ADD, n * ItemTuning.HEADROOM_HP, n);
            case LOW_LATENCY -> stat(sheet, Stat.ATTACK_SPEED, Op.ADD, n * ItemTuning.LOW_LATENCY_SPEED, n);
            case SHORTCUT -> stat(sheet, Stat.MOVE_SPEED, Op.ADD, n * ItemTuning.SHORTCUT_SPEED, n);
            case TURBO_BUTTON -> {
                stat(sheet, Stat.ATTACK_SPEED, Op.ADD, n * ItemTuning.TURBO_SPEED, n);
                stat(sheet, Stat.MOVE_SPEED, Op.ADD, n * ItemTuning.TURBO_SPEED, n);
            }
            case LUCKY_SEED -> stat(sheet, Stat.LUCK, Op.ADD, n * ItemTuning.SEED_LUCK, n);
            case CHERRY_PICK -> stat(sheet, Stat.LUCK, Op.ADD, n * ItemTuning.CHERRY_LUCK, n);
            case CRITICAL_PATH -> stat(sheet, Stat.CRIT_MULTIPLIER, Op.ADD, n * ItemTuning.CRITICAL_DAMAGE, n);
            case HIGH_CONFIDENCE -> stat(sheet, Stat.CRIT_CHANCE, Op.ADD, n * ItemTuning.CONFIDENCE_CRIT, n);
            case CHECKSUM_RING -> stat(sheet, Stat.DAMAGE_REDUCTION, Op.ADD, n * ItemTuning.CHECKSUM_REDUCTION, n);
            default -> {}
        }
    }

    /** What {@code count} copies would leave on this sheet. What only holds in some moment stays as it is while a copy is left. */
    void preview(StatSheet sheet, int count) {
        if (count <= 0) sheet.removeModifiers(source);
        else numbers(sheet, strength(count));
    }

    void setAirborne(ServerPlayer player, int count) {
        StatSheet sheet = Combat.api().stats(player);
        sheet.setModifier(source, Stat.DAMAGE, Op.ADD, strength(count) * ItemTuning.AIR_GAP_DAMAGE);
        sheet.setModifier(source, Stat.DAMAGE_REDUCTION, Op.ADD, ItemTuning.AIR_GAP_REDUCTION_STACKING.of(count) * ItemTuning.AIR_GAP_REDUCTION);
    }

    /** Exception Handler while they are low, Hang Time while they are in the air: so much damage and so much speed of hand, or none. */
    void setBoost(ServerPlayer player, double damage, double speed) {
        StatSheet sheet = Combat.api().stats(player);
        if (damage > 0 || speed > 0) {
            sheet.setModifier(source, Stat.DAMAGE, Op.ADD, damage);
            sheet.setModifier(source, Stat.ATTACK_SPEED, Op.ADD, speed);
        } else {
            sheet.removeModifiers(source);
        }
        gun(player, "fire_rate", speed);
    }

    /** Hot Reload, for as long as it lasts. */
    void setHot(ServerPlayer player, boolean on) {
        double speed = on ? ItemTuning.HOT_RELOAD_SPEED : 0;
        stat(Combat.api().stats(player), Stat.ATTACK_SPEED, Op.ADD, speed, speed);
        gun(player, "fire_rate", speed);
    }

    /** Positive Feedback, after this many crits in a row. */
    void setFeedback(ServerPlayer player, int count, int crits) {
        double speed = strength(count) * crits * ItemTuning.FEEDBACK_SPEED;
        stat(Combat.api().stats(player), Stat.ATTACK_SPEED, Op.ADD, speed, speed);
        gun(player, "fire_rate", speed);
    }

    private void stat(StatSheet sheet, Stat stat, Op op, double value, double n) {
        if (n > 0) sheet.setModifier(source, stat, op, value);
        else sheet.removeModifiers(source);
    }

    /**
     * Movement speed, as a share of what they have. The sheet has it for the inventory's numbers ({@link #numbers}); what moves
     * the player is vanilla's attribute, which their own client reads. Sprinting multiplies what this leaves.
     */
    private void legs(ServerPlayer player, double amount) {
        AttributeInstance instance = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (instance == null) return;
        if (amount > 0) instance.addOrUpdateTransientModifier(new AttributeModifier(source, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        else instance.removeModifier(source);
    }

    /**
     * Iron's Arms reads its gun attributes off the shooter when it composes a shot or a reload, so a
     * plain attribute modifier reaches every gun. Named by id: only the bridge imports Iron's Arms.
     * Transient, so it is never saved with the player.
     */
    private void gun(ServerPlayer player, String attribute, double amount) {
        AttributeInstance instance = BuiltInRegistries.ATTRIBUTE
                .getHolder(ResourceLocation.fromNamespaceAndPath("irons_artifice", attribute))
                .map(player::getAttribute).orElse(null);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(source);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(source, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
