package com.killclaude.dev;

import static com.killclaude.items.ItemTuning.*;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.OwnTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.melee.MeleeTuning;
import com.killclaude.combat.melee.ZeroLatencyTuning;
import com.killclaude.combat.reply.ReplyTuning;
import com.killclaude.combat.spell.SpellTuning;
import com.killclaude.combat.summon.SummonTuning;
import com.killclaude.combat.thrown.ThrownTuning;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemText;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What items say about themselves: that every number is the one the code uses, and that the short line is short (docs/COMBAT_AND_ITEMS.md §3b). */
@GameTestHolder(KillClaude.MODID)
public final class ItemTextGameTests {
    private ItemTextGameTests() {}

    private static final Pattern NUMBER = Pattern.compile("(?<![\\w.])\\d+(?:\\.\\d+)?");
    /** As many letters as two lines above the hotbar hold on a small window ({@code ItemLine.WIDEST}), with room for a whole sentence. */
    private static final int BRIEF = 110;

    private static String text(String key) {
        return Language.getInstance().getOrDefault(key, "");
    }

    /** Every number in the text, in order, against what the code says. Texts round, so a little off is fine. */
    static void says(List<String> wrong, String key, double... real) {
        List<Double> said = new ArrayList<>();
        Matcher number = NUMBER.matcher(text(key));
        while (number.find()) said.add(Double.parseDouble(number.group()));
        boolean same = said.size() == real.length;
        for (int i = 0; same && i < real.length; i++) same = Math.abs(said.get(i) - real[i]) <= Math.min(0.51, 0.051 * Math.max(1, real[i]));
        if (!same) wrong.add(key + " says " + said + ", the code " + Arrays.toString(real));
    }

    private static void item(List<String> wrong, String id, double... real) {
        says(wrong, "item.killclaude." + id, real);
    }

    /** What the card says of two copies and of the most there is. */
    private static void copies(List<String> wrong, Passive passive, double one) {
        item(wrong, passive.id + ".stack", 2, one * passive.strength(2), one * passive.stacking.limit());
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void itemTextsTellTheTruth(GameTestHelper helper) {
        List<String> w = new ArrayList<>();
        for (Passive pull : List.of(Passive.CLOSE_READING, Passive.BULLET_POINTS, Passive.SPELL_CHECK)) {
            item(w, pull.id + ".desc", com.killclaude.combat.loot.LootTuning.PULL * 100);
            copies(w, pull, com.killclaude.combat.loot.LootTuning.PULL * 100);
        }
        // The first wave of items 2.0.
        item(w, "overheat.desc", OVERHEAT_CHANCE * 100);
        item(w, "overheat.more", OVERHEAT_PER_SECOND, OVERHEAT_SECONDS);
        copies(w, Passive.OVERHEAT, OVERHEAT_CHANCE * 100);
        item(w, "first_impression.desc", IMPRESSION_DAMAGE * 100, IMPRESSION_ABOVE * 100);
        item(w, "first_impression.stack", IMPRESSION_DAMAGE * 100);
        item(w, "static_charge.desc", STATIC_EVERY, SHOCK_TICKS / 20.0);
        item(w, "static_charge.more", SHOCK_SHARE * 100, SHOCK_RANGE);
        item(w, "static_charge.stack", SHOCK_TICKS_PER_COPY / 20.0);
        item(w, "frost_byte.desc", FREEZE_CHANCE * 100, com.killclaude.combat.status.Statuses.CHILLS_TO_FREEZE);
        item(w, "frost_byte.more", com.killclaude.combat.status.Statuses.CHILL_SLOW * 100, com.killclaude.combat.status.Statuses.CHILL_TICKS / 20.0,
                com.killclaude.combat.status.Statuses.FREEZE_TICKS / 20.0);
        copies(w, Passive.FROST_BYTE, FREEZE_CHANCE * 100);
        item(w, "heap_space.desc", CACHE_MOST / 2);
        item(w, "heap_space.more", CACHE_TICKS / 20.0);
        item(w, "heap_space.stack", CACHE_MOST_PER_COPY / 2);
        item(w, "checkpoint.desc", CHECKPOINT_HP / 2);
        item(w, "checkpoint.stack", CHECKPOINT_HP / 2);
        item(w, "mark_sweep.desc", COLLECTOR_HP / 2);
        item(w, "mark_sweep.stack", COLLECTOR_HP / 2);
        item(w, "payload.desc", PAYLOAD_REACH, PAYLOAD_DAMAGE * 100);
        item(w, "payload.stack", PAYLOAD_DAMAGE * 100, PAYLOAD_REACH_MOST);
        item(w, "jump_table.desc", JUMP_TABLE_DAMAGE);
        item(w, "jump_table.more", JUMP_TABLE_RADIUS);
        item(w, "jump_table.stack", JUMP_TABLE_DAMAGE);
        item(w, "return_call.stack", 1);
        item(w, "load_balancer.desc", BALANCER_JUMPS, BALANCER_GROWTH * 100);
        item(w, "load_balancer.stack", BALANCER_JUMPS);
        item(w, "exception_handler.desc", HANDLER_BELOW * 100, HANDLER_BOOST * 100, HANDLER_BOOST * 100);
        item(w, "exception_handler.stack", HANDLER_BOOST_PER_COPY * 100);
        item(w, "hang_time.desc", HANG_SPEED * 100);
        item(w, "hang_time.stack", HANG_SPEED_PER_COPY * 100);
        // The second wave.
        item(w, "last_token.desc", 1 + TOKEN_DAMAGE);
        item(w, "last_token.stack", TOKEN_DAMAGE);
        item(w, "recursion.desc", RECURSION_CHANCE * 100);
        copies(w, Passive.RECURSION, RECURSION_CHANCE * 100);
        item(w, "flush.desc", FLUSH_RADIUS, FLUSH_DAMAGE);
        item(w, "flush.stack", FLUSH_DAMAGE);
        item(w, "follow_through.desc", FOLLOW_EVERY, FOLLOW_DAMAGE);
        item(w, "follow_through.more", FOLLOW_LENGTH);
        item(w, "follow_through.stack", FOLLOW_DAMAGE);
        item(w, "thermal_throttle.desc", THROTTLE_SOFTER * 100, THROTTLE_DAMAGE * 100);
        item(w, "thermal_throttle.stack", THROTTLE_DAMAGE * 100, 2, THROTTLE_SOFTER * 100 * Passive.THERMAL_THROTTLE.strength(2), THROTTLE_SOFTER * 100 * Passive.THERMAL_THROTTLE.stacking.limit());
        item(w, "root_access.desc", ROOT_DAMAGE * 100);
        item(w, "root_access.stack", ROOT_DAMAGE * 100);
        item(w, "under_load.desc", LOAD_DAMAGE * 100, LOAD_RANGE, LOAD_MOST);
        item(w, "under_load.stack", LOAD_DAMAGE * 100);
        item(w, "package_manager.desc", PACKAGE_EVERY);
        item(w, "package_manager.stack", 1);
        item(w, "deep_freeze.desc", BAND_HIT, SHATTER_SHARE * 100);
        item(w, "deep_freeze.more", SHATTER_MOST, SHATTER_RADIUS, 2);
        item(w, "deep_freeze.stack", SHATTER_SHARE * 100);
        item(w, "power_surge.desc", SURGE_TICKS / 20.0);
        item(w, "power_surge.more", SURGE_TARGETS, SURGE_RANGE, SURGE_DAMAGE);
        item(w, "power_surge.stack", SURGE_DAMAGE);
        item(w, "terminal_velocity.desc", TERMINAL_DAMAGE, TERMINAL_REACH);
        item(w, "terminal_velocity.more", DESCENT_MIN_FALL);
        item(w, "terminal_velocity.stack", 1);
        item(w, "double_dispatch.desc", DISPATCH_CHANCE * 100);
        copies(w, Passive.DOUBLE_DISPATCH, DISPATCH_CHANCE * 100);
        item(w, "headroom.desc", HEADROOM_HP / 2);
        item(w, "headroom.stack", HEADROOM_HP / 2);
        item(w, "low_latency.desc", LOW_LATENCY_SPEED * 100);
        copies(w, Passive.LOW_LATENCY, LOW_LATENCY_SPEED * 100);
        item(w, "shortcut.desc", SHORTCUT_SPEED * 100);
        copies(w, Passive.SHORTCUT, SHORTCUT_SPEED * 100);
        item(w, "turbo_button.desc", TURBO_SPEED * 100, TURBO_SPEED * 100, TURBO_SPEED * 100);
        copies(w, Passive.TURBO_BUTTON, TURBO_SPEED * 100);
        item(w, "autocomplete.desc", AUTOCOMPLETE_EVERY, AUTOCOMPLETE_DAMAGE);
        item(w, "autocomplete.more", AUTOCOMPLETE_RANGE);
        item(w, "autocomplete.stack", AUTOCOMPLETE_DAMAGE);
        item(w, "stack_trace.desc", STACK_TRACE_BONUS * 100, STACK_TRACE_TICKS / 20.0);
        item(w, "stack_trace.stack", STACK_TRACE_BONUS * 100);
        item(w, "warm_cache.desc", WARM_CACHE_TICKS / 20.0);
        copies(w, Passive.WARM_CACHE, WARM_CACHE_TICKS / 20.0);
        item(w, "lazy_loading.desc", LAZY_LOADING_SPEED * 100);
        copies(w, Passive.LAZY_LOADING, LAZY_LOADING_SPEED * 100);
        item(w, "fine_tune.desc", FINE_TUNE_PER_HIT * 100, FINE_TUNE_CAP * 100);
        item(w, "fine_tune.more", FINE_TUNE_MEMORY_TICKS / 20.0);
        item(w, "fine_tune.stack", FINE_TUNE_CAP_PER_COPY * 100);
        item(w, "air_gap.desc", AIR_GAP_DAMAGE * 100, AIR_GAP_REDUCTION * 100);
        item(w, "air_gap.stack", AIR_GAP_DAMAGE * 100, AIR_GAP_REDUCTION_STACKING.of(2) * AIR_GAP_REDUCTION * 100, 2, AIR_GAP_REDUCTION_STACKING.limit() * AIR_GAP_REDUCTION * 100);
        item(w, "gradient_descent.desc", DESCENT_DAMAGE_PER_BLOCK);
        item(w, "gradient_descent.more", DESCENT_MIN_FALL, DESCENT_MAX_FALL * DESCENT_DAMAGE_PER_BLOCK, DESCENT_RADIUS);
        item(w, "gradient_descent.stack", DESCENT_DAMAGE_PER_BLOCK);
        item(w, "retry.desc", RETRY_CHANCE * 100);
        copies(w, Passive.RETRY, RETRY_CHANCE * 100);
        item(w, "zero_shot.desc");
        item(w, "zero_shot.stack", ZERO_SHOT_PER_COPY * 100);
        item(w, "attention_head.desc", 20.0 / ATTENTION_INTERVAL, ATTENTION_DAMAGE, ATTENTION_DAMAGE_FULL);
        item(w, "attention_head.more", ATTENTION_FULL_SHOTS, ATTENTION_RANGE);
        item(w, "backprop.desc", BACKPROP_FACTOR);
        item(w, "backprop.more", BACKPROP_MAX, BACKPROP_RADIUS);
        item(w, "lucky_seed.desc", SEED_LUCK);
        copies(w, Passive.LUCKY_SEED, SEED_LUCK);
        item(w, "memory_leak.desc", LEAK_CHANCE * 100, BLEED_PER_SECOND * BLEED_SECONDS);
        item(w, "memory_leak.more", BLEED_SECONDS);
        copies(w, Passive.MEMORY_LEAK, LEAK_CHANCE * 100);
        item(w, "high_confidence.desc", CONFIDENCE_CRIT * 100);
        copies(w, Passive.HIGH_CONFIDENCE, CONFIDENCE_CRIT * 100);
        item(w, "positive_feedback.desc", FEEDBACK_SPEED * 100, FEEDBACK_TICKS / 20.0, FEEDBACK_MOST);
        copies(w, Passive.POSITIVE_FEEDBACK, FEEDBACK_SPEED * 100);
        item(w, "burn_rate.desc", BURN_RATE_PER_SECOND * BURN_RATE_SECONDS);
        item(w, "burn_rate.more", BURN_RATE_SECONDS, BURN_RATE_RADIUS);
        item(w, "burn_rate.stack", BURN_RATE_PER_SECOND * BURN_RATE_SECONDS);
        item(w, "chain_of_thought.desc", THOUGHT_CHANCE * 100, THOUGHT_JUMPS, THOUGHT_SHARE * 100);
        item(w, "chain_of_thought.more", THOUGHT_RANGE);
        item(w, "chain_of_thought.stack", THOUGHT_SHARE * 100);
        item(w, "webhook.desc", WEBHOOK_CHANCE * 100, WEBHOOK_SHARE * 100);
        item(w, "webhook.stack", WEBHOOK_SHARE * 100);
        item(w, "bug_report.desc", REPORT_BONUS * 100, REPORT_EFFECTS);
        item(w, "bug_report.stack", REPORT_BONUS * 100);
        item(w, "segfault.more", BLEED_PER_SECOND * BLEED_SECONDS, BLEED_SECONDS, SEGFAULT_MOST, SEGFAULT_RADIUS);
        item(w, "segfault.stack", BLEED_PER_SECOND * BLEED_SECONDS);
        item(w, "orphan_process.desc", ORPHANS, ORPHAN_DAMAGE);
        item(w, "orphan_process.more", SEEK_RANGE);
        item(w, "orphan_process.stack", ORPHAN_DAMAGE);
        item(w, "warm_boot_band.desc", BAND_HIT, WARM_SHARE * 100);
        item(w, "warm_boot_band.more", WARM_SECONDS, WARM_RADIUS, BAND_COOLDOWN / 20.0);
        item(w, "warm_boot_band.stack", WARM_SHARE * 100);
        item(w, "cold_boot_band.desc", BAND_HIT, COLD_SHARE * 100);
        item(w, "cold_boot_band.more", COLD_TICKS / 20.0, BAND_COOLDOWN / 20.0);
        item(w, "cold_boot_band.stack", COLD_SHARE * 100);
        item(w, "fan_out.desc", FAN_BOLTS);
        item(w, "fan_out.stack", FAN_PER_COPY * 100);
        item(w, "broadcast_storm.desc", STORM_TARGETS, 20.0 / STORM_EVERY, STORM_DAMAGE);
        item(w, "broadcast_storm.more", STORM_TICKS / 20.0, STORM_REST / 20.0, STORM_RANGE, 1);
        item(w, "broadcast_storm.stack", STORM_DAMAGE);
        item(w, "blast_radius.desc", BLAST_SHARE * 100);
        item(w, "blast_radius.more", BLAST_RADIUS);
        item(w, "blast_radius.stack", BLAST_SHARE * 100);
        item(w, "critical_path.desc", CRITICAL_DAMAGE * 100);
        item(w, "critical_path.stack", CRITICAL_DAMAGE * 100);
        item(w, "cherry_pick.desc", CHERRY_LUCK);
        item(w, "cherry_pick.stack", CHERRY_LUCK);
        item(w, "backport.desc", BACKPORT_HP * BACKPORT_SECONDS / 2);
        item(w, "backport.more", BACKPORT_SECONDS, BACKPORT_RANGE);
        item(w, "backport.stack", BACKPORT_HP * BACKPORT_SECONDS / 2);
        item(w, "hot_reload.desc", HOT_RELOAD_SPEED * 100, HOT_RELOAD_TICKS / 20.0);
        copies(w, Passive.HOT_RELOAD, HOT_RELOAD_TICKS / 20.0);
        item(w, "rollback.more", ROLLBACK_HP / 2);
        item(w, "rollback.stack", ROLLBACK_HP / 2);
        item(w, "drop_table.desc", Move.Tuning.SLAM_DAMAGE_BASE, Move.Tuning.SLAM_DAMAGE_PER_BLOCK);
        item(w, "drop_table.more", Move.Tuning.SLAM_DAMAGE_BASE + Move.Tuning.SLAM_FULL_HEIGHT * Move.Tuning.SLAM_DAMAGE_PER_BLOCK);
        item(w, "bounce_buffer.desc", Move.Tuning.WALL_KICK_DAMAGE * 100, Move.Tuning.WALL_KICK_DAMAGE_TICKS / 20.0);
        item(w, "bounce_buffer.stack", Move.Tuning.WALL_KICK_DAMAGE * 100);
        item(w, "skip_connection.desc", Move.Tuning.LEAP_DAMAGE);
        item(w, "skip_connection.more", Move.Tuning.LEAP_COOLDOWN / 20.0);
        item(w, "skip_connection.stack", Move.Tuning.LEAP_DAMAGE);
        item(w, "pretraining.desc", PRETRAINING_DAMAGE * 100);
        item(w, "pretraining.stack", PRETRAINING_DAMAGE * 100);
        item(w, "overfitting.desc", OVERFITTING_DAMAGE * 100);
        item(w, "overfitting.more", OVERFITTING_MOST);
        item(w, "overfitting.stack", OVERFITTING_DAMAGE * 100);
        item(w, "frozen_weights.desc", FROZEN_DAMAGE * 100);
        item(w, "frozen_weights.stack", FROZEN_DAMAGE * 100);
        item(w, "token_limit.desc", LIMIT_CRIT * 100, LIMIT_TOKENS);
        item(w, "token_limit.more", LIMIT_MOST * 100);
        item(w, "token_limit.stack", LIMIT_CRIT * 100, LIMIT_TOKENS, LIMIT_MOST * 100);
        item(w, "regularization.desc", REGULARIZATION_DAMAGE * 100);
        item(w, "regularization.more", REGULARIZATION_MOST * 100);
        item(w, "regularization.stack", REGULARIZATION_DAMAGE * 100, REGULARIZATION_MOST * 100);
        item(w, "quick_draw.desc", QUICK_DRAW_TICKS / 20.0, QUICK_DRAW_DAMAGE * 100);
        item(w, "quick_draw.stack", QUICK_DRAW_DAMAGE * 100);
        item(w, "checksum_ring.desc", CHECKSUM_REDUCTION * 100);
        copies(w, Passive.CHECKSUM_RING, CHECKSUM_REDUCTION * 100);
        item(w, "rate_limit_bracelet.desc", RATE_LIMIT_DAMAGE / 2, RATE_LIMIT_WINDOW / 20.0, RATE_LIMIT_CUT * 100);
        copies(w, Passive.RATE_LIMIT_BRACELET, RATE_LIMIT_CUT * 100);
        item(w, "heartbeat_pendant.desc", 0.5, HEARTBEAT_INTERVAL / 20.0);
        item(w, "heartbeat_pendant.more", HEARTBEAT_DELAY / 20.0);
        item(w, "heartbeat_pendant.stack", 2, HEARTBEAT_INTERVAL / 20.0 / Passive.HEARTBEAT_PENDANT.strength(2), HEARTBEAT_INTERVAL / 20.0 / Passive.HEARTBEAT_PENDANT.stacking.limit());
        item(w, "cascading_failure.desc", CASCADE_SHARE * 100);
        item(w, "cascading_failure.more", CASCADE_MOST, CASCADE_RADIUS);
        item(w, "cascading_failure.stack", CASCADE_SHARE * 100);
        item(w, "rounding_ring.desc", ROUNDING_HP / 2);
        copies(w, Passive.ROUNDING_RING, ROUNDING_HP / 2);
        item(w, "grace_period.desc", GRACE_TICKS / 20.0, GRACE_CUT * 100);
        copies(w, Passive.GRACE_PERIOD, GRACE_CUT * 100);
        item(w, "firewall_bracelet.desc", FIREWALL_CUT * 100);
        copies(w, Passive.FIREWALL_BRACELET, FIREWALL_CUT * 100);
        item(w, "backoff_anklet.desc", BACKOFF_MEMORY_TICKS / 20.0, BACKOFF_CUT * 100, BACKOFF_HITS);
        copies(w, Passive.BACKOFF_ANKLET, BACKOFF_CUT * 100);
        item(w, "circuit_breaker.more", BREAKER_DAMAGE, BREAKER_RADIUS, BREAKER_COOLDOWN / 20.0);
        item(w, "circuit_breaker.stack", 2, BREAKER_COOLDOWN / 20.0 / Passive.CIRCUIT_BREAKER.strength(2), BREAKER_COOLDOWN / 20.0 / Passive.CIRCUIT_BREAKER.stacking.limit());
        item(w, "failover_necklace.desc", FAILOVER_BELOW / 2, FAILOVER_HP / 2);
        item(w, "failover_necklace.more", FAILOVER_TICKS / 20.0, FAILOVER_COOLDOWN / 20.0);
        item(w, "failover_necklace.stack", FAILOVER_HP / 2);

        item(w, "heart_container.desc", CONTAINER_HP / 2);
        item(w, "heart_piece.desc", PIECES_PER_CONTAINER);
        item(w, "hard_reset.desc", ThrownTuning.FRAG_DAMAGE, ThrownTuning.FRAG_RADIUS);
        item(w, "rate_limiter.desc", ThrownTuning.STASIS_TICKS / 20.0, (ThrownTuning.STASIS_SLOW_AMPLIFIER + 1) * 15);
        item(w, "rate_limiter.more", ThrownTuning.STASIS_RADIUS);
        item(w, "blade.desc", 3, KitTuning.BLADE_LIGHT_DAMAGE, KitTuning.BLADE_LIGHT_DAMAGE, KitTuning.BLADE_CLEAVE_DAMAGE);
        item(w, "blade.more", KitTuning.RISING_DAMAGE, KitTuning.RISING_COOLDOWN / 20.0);
        item(w, "pointer.desc", 3, MeleeTuning.THRUST_DAMAGE, MeleeTuning.LONG_THRUST_DAMAGE);
        item(w, "pointer.more", MeleeTuning.SKEWER_DAMAGE, MeleeTuning.SKEWER_RECHARGE / 20.0);
        item(w, "tab_shift.desc", 3, MeleeTuning.CUT_DAMAGE, MeleeTuning.CROSS_DAMAGE);
        item(w, "tab_shift.more", MeleeTuning.DANCE_TICKS / 20.0, MeleeTuning.DANCE_DAMAGE);
        item(w, "legacy_code.desc", 2, MeleeTuning.SLAB_DAMAGE, MeleeTuning.SMASH_DAMAGE, MeleeTuning.WOUND * MeleeTuning.WOUND_SECONDS, MeleeTuning.WOUND_SECONDS);
        item(w, "legacy_code.more", MeleeTuning.PLUNGE_DAMAGE, MeleeTuning.PLUNGE_RADIUS, MeleeTuning.CODE_REACH, MeleeTuning.CODE_DAMAGE, MeleeTuning.PLUNGE_RECHARGE / 20.0);
        item(w, "git_pull.desc", 2, MeleeTuning.POLE_DAMAGE, MeleeTuning.ROUND_DAMAGE);
        item(w, "git_pull.more", MeleeTuning.HOOK_DAMAGE, MeleeTuning.HOOK_RECHARGE / 20.0);
        item(w, "ban_hammer.desc", MeleeTuning.HAMMER_DAMAGE, MeleeTuning.POUND_DAMAGE, STACK_TRACE_BONUS * 100, MeleeTuning.BANNED_TICKS / 20.0);
        item(w, "ban_hammer.more", MeleeTuning.BAN_DAMAGE, MeleeTuning.BAN_WAVE_DAMAGE, MeleeTuning.BAN_WAVE_RADIUS, MeleeTuning.BAN_WALL_DAMAGE, MeleeTuning.BAN_RECHARGE / 20.0);
        item(w, "zip_bomb.desc", ThrownTuning.ZIP_RADIUS, ThrownTuning.ZIP_DAMAGE);
        item(w, "cherry_picks.desc", ThrownTuning.PICK_DAMAGE, ThrownTuning.PICKS);
        item(w, "cherry_picks.more", ThrownTuning.PICK_BACK_DAMAGE);
        item(w, "throw_exception.desc", ThrownTuning.JAVELIN_DAMAGE, ThrownTuning.JAVELIN_FULL_DAMAGE);
        item(w, "throw_exception.more", 3, ThrownTuning.JAVELIN_DAMAGE, ThrownTuning.VAULT_RECHARGE / 20.0);
        item(w, "zero_latency.desc", 2, ZeroLatencyTuning.KATANA_DAMAGE, ZeroLatencyTuning.KATANA_LAST_DAMAGE, ZeroLatencyTuning.GHOST_SHARE * 100);
        item(w, "zero_latency.more", ZeroLatencyTuning.FIELD_REACH, ZeroLatencyTuning.FIELD_TICKS / 20.0, ZeroLatencyTuning.RECHARGE / 20.0);
        item(w, "reply_all.desc", ReplyTuning.REPLY_DAMAGE, ReplyTuning.DAMAGE);
        item(w, "reply_all.more", ReplyTuning.COPIES, ReplyTuning.COPY_DAMAGE, ReplyTuning.ROUND_DAMAGE);
        item(w, "reply_all.big", ReplyTuning.HOLD_TICKS / 20.0, ReplyTuning.HOLD_MOST, ReplyTuning.HOLD_RANGE, ReplyTuning.SEND_DAMAGE, ReplyTuning.SEND_EACH);
        item(w, "zero_latency.big", ZeroLatencyTuning.FIELD_DAMAGE, ZeroLatencyTuning.PASS_DAMAGE, ZeroLatencyTuning.CUTS_COUNT, ZeroLatencyTuning.FIELD_SHARP_TICKS / 20.0, ZeroLatencyTuning.SPLIT_DAMAGE, ZeroLatencyTuning.SPLIT_REACH);
        item(w, "singularity.desc", 2, MeleeTuning.HEAVY_DAMAGE, MeleeTuning.CRUSH_DAMAGE);
        item(w, "singularity.more", MeleeTuning.COLLAPSE_REACH, MeleeTuning.COLLAPSE_DAMAGE, MeleeTuning.COLLAPSE_RECHARGE / 20.0);
        item(w, "hard_fork.desc", 2, MeleeTuning.TINE_DAMAGE, MeleeTuning.LONG_TINE_DAMAGE);
        item(w, "hard_fork.more", MeleeTuning.FORK_DAMAGE, 2, 4, MeleeTuning.CRACK_DAMAGE, MeleeTuning.FORK_RECHARGE / 20.0);
        item(w, "backslash.desc", 2, MeleeTuning.SABRE_DAMAGE, MeleeTuning.SABRE_LAST_DAMAGE);
        item(w, "backslash.more", MeleeTuning.BACK_DAMAGE, MeleeTuning.BACK_RECHARGE / 20.0);
        item(w, "brute_force.desc", MeleeTuning.CLUB_DAMAGE, MeleeTuning.CLUB_DOWN_DAMAGE);
        item(w, "brute_force.more", MeleeTuning.BRUTE_LEAST, MeleeTuning.BRUTE_MOST, MeleeTuning.BRUTE_FULL / 20.0, MeleeTuning.BRUTE_RECHARGE / 20.0);
        item(w, "cron_job.desc", 2, MeleeTuning.SCYTHE_DAMAGE, MeleeTuning.SCYTHE_ROUND_DAMAGE);
        item(w, "cron_job.more", MeleeTuning.CRON_DAMAGE, MeleeTuning.CRON_RUNS, MeleeTuning.CRON_EVERY / 20.0, MeleeTuning.CRON_RECHARGE / 20.0);
        item(w, "ping.desc", 3, MeleeTuning.RAPIER_DAMAGE, MeleeTuning.RAPIER_LONG_DAMAGE);
        item(w, "ping.more", MeleeTuning.PING_REACH, MeleeTuning.PING_DAMAGE, MeleeTuning.PING_RECHARGE / 20.0);
        item(w, "force_quit.desc", 2, MeleeTuning.AXE_DAMAGE, MeleeTuning.AXE_DOWN_DAMAGE);
        item(w, "force_quit.more", MeleeTuning.QUIT_DAMAGE, MeleeTuning.QUIT_TIMES, MeleeTuning.QUIT_BELOW * 100, MeleeTuning.QUIT_RECHARGE / 20.0, MeleeTuning.QUIT_AGAIN / 20.0);
        item(w, "daisy_chain.desc", 2, MeleeTuning.LINK_DAMAGE, MeleeTuning.LINK_LAST_DAMAGE);
        item(w, "daisy_chain.more", MeleeTuning.LASH_REACH, MeleeTuning.LASH_DAMAGE, MeleeTuning.LASH_LINKS, MeleeTuning.LASH_RECHARGE / 20.0);
        item(w, "swap_space.desc", SWAP_DAMAGE * 100, PackRules.ROW);
        item(w, "wolf_whistle.desc", SummonTuning.WOLF_BITE_DAMAGE);
        item(w, "wolf_whistle.more", SummonTuning.CAP);
        item(w, "tagging_whip.desc", SummonTuning.WHIP_DAMAGE, SummonTuning.TAG_COMPANION_BONUS * 100, SummonTuning.TAG_TICKS / 20.0);

        item(w, "spark_wand.desc", SpellTuning.SPARK_DAMAGE);
        item(w, "spark_wand.big", SpellTuning.STRIKE_DAMAGE, SpellTuning.STRIKE_CHAIN_DAMAGE, SpellTuning.STRIKE_CHAINS, SpellTuning.STRIKE_RECHARGE / 20.0);
        item(w, "ember_wand.desc", SpellTuning.EMBER_DAMAGE);
        item(w, "ember_wand.big", SpellTuning.METEOR_DAMAGE, SpellTuning.METEOR_RECHARGE / 20.0);
        item(w, "frost_wand.desc", SpellTuning.FROST_SHARDS, SpellTuning.FROST_DAMAGE);
        item(w, "frost_wand.big", SpellTuning.WAVE_DAMAGE, SpellTuning.WAVE_RECHARGE / 20.0);
        item(w, "heavy_load.desc", SpellTuning.ROCK_DAMAGE);
        item(w, "heavy_load.big", SpellTuning.LOAD_DAMAGE, SpellTuning.LOAD_RECHARGE / 20.0);
        item(w, "dark_mode.desc", SpellTuning.NIGHT_SPLINTERS, SpellTuning.NIGHT_DAMAGE);
        item(w, "dark_mode.big", SpellTuning.MOON_BURST_DAMAGE, SpellTuning.MOON_RECHARGE / 20.0);
        item(w, "scroll_of_undo.desc", SpellTuning.UNDO_TICKS / 20.0);
        item(w, "scroll_of_firewall.desc", SpellTuning.WALL_TICKS / 20.0);
        item(w, "scroll_of_firewall.more", SpellTuning.WALL_WIDTH, SpellTuning.WALL_DAMAGE * 20 / SpellTuning.FIREWALL_DAMAGE_EVERY);
        item(w, "scroll_of_meteor_shower.desc", SpellTuning.SHOWER_ROCKS, SpellTuning.SHOWER_DAMAGE);
        item(w, "echo_wand.desc", SpellTuning.ECHO_DAMAGE, SpellTuning.ECHO_DELAY / 20.0);
        item(w, "static_wand.desc", SpellTuning.STATIC_TARGETS, SpellTuning.STATIC_DAMAGE * 20 / SpellTuning.STATIC_INTERVAL);
        item(w, "static_wand.more", (1 - SpellTuning.STATIC_MOVE) * 100, SpellTuning.STATIC_RANGE);
        item(w, "book_of_cold_storage.more", SpellTuning.COLD_STORAGE_TICKS / 20.0, SpellTuning.COLD_STORAGE_RANGE);
        item(w, "book_of_fork_bomb.desc", 2, 4, 8, SpellTuning.FORK_BOMB_DAMAGE);
        item(w, "book_of_firewall.desc", SpellTuning.FIREWALL_TICKS / 20.0);
        item(w, "book_of_firewall.more", SpellTuning.FIREWALL_DAMAGE * 20 / SpellTuning.FIREWALL_DAMAGE_EVERY);
        item(w, "book_of_garbage_collection.desc", SpellTuning.HOLE_BURST_DAMAGE);
        item(w, "book_of_garbage_collection.more", SpellTuning.HOLE_TICKS / 20.0, SpellTuning.HOLE_RADIUS);
        item(w, "book_of_full_attention.desc", SpellTuning.BEAM_DAMAGE * SpellTuning.BEAM_TICKS / SpellTuning.BEAM_DAMAGE_EVERY, SpellTuning.BEAM_TICKS / 20.0);

        says(w, "killclaude.gun.token_stream.desc", OwnTuning.STREAM_PER_HIT * OwnTuning.STREAM_MAX_HITS * 100);
        says(w, "killclaude.gun.popup_blocker.desc", OwnTuning.WINDOWS);
        says(w, "killclaude.gun.hot_path.desc", OwnTuning.FLARE_DAMAGE);
        says(w, "killclaude.gun.full_stop.desc", OwnTuning.PUNCTUATION_ROW, OwnTuning.PUNCTUATION_LAST * 100);
        says(w, "killclaude.gun.kernel_panic.desc", OwnTuning.PANIC_AGAIN * 100);
        says(w, "killclaude.gun.beam_search.desc", OwnTuning.BEAM_FORKS);
        says(w, "killclaude.gun.ship_it.desc", OwnTuning.SHIP_HOTFIXES);
        says(w, "killclaude.gun.final_answer.desc", OwnTuning.STOP_SEQUENCE_MULTIPLIER * 100);
        says(w, "killclaude.gun.cold_start.desc", OwnTuning.FIRST_TOKEN_MULTIPLIER * 100);
        says(w, "killclaude.gun.keep_alive.desc", OwnTuning.CACHE_HIT_ROUNDS);
        for (GunBuild build : GunBuilds.all()) for (String text : new String[] {".desc", ".lore"}) {
            if (!Language.getInstance().has("killclaude.gun." + build.id() + text)) w.add(build.id() + " has no " + text);
        }
        says(w, "killclaude.gun.edge_case.desc", OwnTuning.BANK_PER_BOUNCE * 100);
        says(w, "killclaude.gun.long_context.desc", OwnTuning.LINE_PER_ENEMY * 100);
        helper.assertTrue(w.isEmpty(), String.join("; ", w));
        helper.succeed();
    }

    /** Everything a chest can hold of ours has its sentence, and it is short enough to read in a fight. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void everyItemHasAShortLine(GameTestHelper helper) {
        List<ItemStack> all = new ArrayList<>();
        for (Passive passive : Passive.values()) all.add(new ItemStack(ItemModule.item(passive)));
        for (WeaponLoot.Entry entry : WeaponLoot.all()) all.add(entry.stack().get());
        for (var item : List.of(ItemModule.PATCH, ItemModule.UPDATE, ItemModule.HEART_PIECE, ItemModule.HEART_CONTAINER, ItemModule.TOKEN_COIN)) all.add(new ItemStack(item.get()));
        List<String> wrong = new ArrayList<>();
        for (ItemStack stack : all) {
            Component brief = ItemText.brief(stack);
            if (brief == null) wrong.add(stack.getHoverName().getString() + " has no short line");
            else if (brief.getString().length() > BRIEF) wrong.add(stack.getHoverName().getString() + "'s line has " + brief.getString().length() + " letters");
        }
        // Bold and coloured by the code, and nothing lost on the way.
        String plain = "A 15% chance to bleed for 8 damage.";
        Component line = ItemText.line(Component.literal(plain));
        if (!line.getString().equals(plain)) wrong.add("the line became " + line.getString());
        long bold = line.toFlatList().stream().filter(part -> part.getStyle().isBold()).count();
        if (bold != 3) wrong.add(bold + " bold pieces instead of 3");
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
