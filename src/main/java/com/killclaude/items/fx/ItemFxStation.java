package com.killclaude.items.fx;

import com.killclaude.combat.HitTag;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every item effect, played in front of whoever presses, with nothing to fight. */
@PlaygroundStation
public final class ItemFxStation extends BasicStation {
    public ItemFxStation() {
        super("item_fx", "ITEM EFFECTS", District.LOOT, 23, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("fire", "Fire ring", "Warm Boot Band", p -> ItemFx.fireRing(p.serverLevel(), ahead(p, 7, 1), ItemTuning.WARM_RADIUS)),
                StationButton.action("frost", "Ice shards", "Cold Boot Band", p -> ItemFx.bandFrost(p.serverLevel(), ahead(p, 4, 0), 1.2)),
                StationButton.action("wave_blast", "Blast Radius", "fireball", p -> ItemFx.blast(p.serverLevel(), ahead(p, 6, 1), ItemTuning.BLAST_RADIUS, 0.3)),
                StationButton.action("wave_cascade", "Cascading Failure", "layered blast", p -> ItemFx.cascade(p.serverLevel(), ahead(p, 8, 1), ItemTuning.CASCADE_RADIUS, 1)),
                StationButton.action("missile", "Missile", "Webhook", p -> missiles(p, 1)),
                StationButton.action("missiles", "Six missiles", "Orphan Process", p -> missiles(p, 6)),
                StationButton.action("lightning", "Chain lightning", "three jumps", ItemFxStation::lightning),
                StationButton.action("hit_spark", "Hit: lightning", "spark", p -> impact(p, HitTag.LIGHTNING)),
                StationButton.action("hit_fire", "Hit: fire", "embers", p -> impact(p, HitTag.FIRE)),
                StationButton.action("hit_cold", "Hit: cold", "frost", p -> impact(p, HitTag.COLD)),
                StationButton.action("hit_bleed", "Hit: bleed", "red drops", p -> impact(p, HitTag.BLEED)),
                StationButton.action("puff", "Double jump", "cloud", p -> ItemFx.puff(p.serverLevel(), null, ahead(p, 3, 0.8))),
                StationButton.action("dust", "Hard landing", "dust", p -> ItemFx.dust(p.serverLevel(), ahead(p, 4, 0), 1.8, 0.5)),
                StationButton.action("slam", "Gradient Descent", "slam", p -> {
                    Vec3 at = ahead(p, 5, 0);
                    ItemFx.dust(p.serverLevel(), at, ItemTuning.DESCENT_RADIUS, 1);
                    ItemFx.shockwave(p.serverLevel(), at.add(0, 0.15, 0), ItemTuning.DESCENT_RADIUS, 0.7);
                }),
                StationButton.action("shock", "Shocked", "crackles 4 seconds", p -> Statuses.hold(null, dummy(p, 4, 0, 100), Status.SHOCK, ItemTuning.SHOCK_TICKS, 1)),
                StationButton.action("zap", "Shock passes on", "thin, white, quick", ItemFxStation::zap),
                StationButton.action("chill", "Chills 1 to 4", "frost builds up", ItemFxStation::chills),
                StationButton.action("freeze", "Frozen", "then it breaks", p -> Statuses.chill(null, dummy(p, 4, 0, 90), Statuses.CHILLS_TO_FREEZE)),
                StationButton.action("jump_ring", "Jump Table", "ring out and down", p -> ItemFx.jumpRing(p.serverLevel(), ahead(p, 5, 1.6), ItemTuning.JUMP_TABLE_RADIUS)),
                StationButton.action("turn", "Return Call", "a bolt turns", ItemFxStation::turn),
                StationButton.action("ignite", "Overheat", "catches fire", p -> ItemFx.ignite(p.serverLevel(), dummy(p, 4, 0, 40))),
                StationButton.action("low", "Exception Handler", "low on health", p -> ItemFx.aura(dummy(p, 4, 0, 100), true, false)),
                StationButton.action("hang", "Hang Time", "in the air", p -> ItemFx.aura(dummy(p, 4, 1.5, 100), false, true)),
                StationButton.action("gold", "Heap Space", "golden piece", p -> ItemFx.gold(p, ahead(p, 6, 1))),
                StationButton.action("sweep", "Mark and Sweep", "heal from the fallen", p -> ItemFx.heal(p, ahead(p, 6, 1), 0.4)),
                StationButton.action("unit_test", "Unit Test", "small heal", p -> ItemFx.heal(p, p.position(), 0.2)),
                StationButton.action("checkpoint", "Checkpoint", "room cleared", p -> ItemFx.heal(p, p.position(), 0.5)),
                StationButton.action("payload", "Payload blast", "shockwave and more", p -> {
                    Vec3 at = ahead(p, 7, 1);
                    ItemFx.shockwave(p.serverLevel(), at, ItemTuning.BLAST_RADIUS + ItemTuning.PAYLOAD_REACH, 0.3);
                    ItemFx.payload(p.serverLevel(), at, ItemTuning.BLAST_RADIUS + ItemTuning.PAYLOAD_REACH);
                }),
                StationButton.action("ladder", "LADDER", "the four steps", ItemFxStation::ladder),
                StationButton.action("salvo", "Fan-Out salvo", "three, one after one", ItemFxStation::salvo),
                StationButton.action("orphans", "Orphan Process", "out of the fallen", p -> ItemFx.orphans(p.serverLevel(), ahead(p, 7, 1))),
                StationButton.action("broadcast", "Broadcast Storm", "heavy lightning", ItemFxStation::broadcast),
                StationButton.action("crit", "Critical Path", "a crit", p -> ItemFx.crit(p.serverLevel(), dummy(p, 5, 0, 30))),
                StationButton.action("cherry", "Cherry-Pick", "second try paid", ItemFx::cherry),
                StationButton.action("shatter", "Deep Freeze", "the ice bursts", p -> ItemFx.shatter(p.serverLevel(), ahead(p, 8, 1), ItemTuning.SHATTER_RADIUS)),
                StationButton.action("surge", "Power Surge", "a standing storm", ItemFxStation::surge),
                StationButton.action("crater", "Terminal Velocity", "crater and column", p -> {
                    Vec3 at = ahead(p, 9, 0);
                    ItemFx.crater(p.serverLevel(), at, ItemTuning.DESCENT_RADIUS * ItemTuning.TERMINAL_REACH);
                    DelayedHits.later(8, () -> ItemFx.column(p.serverLevel(), at));
                }),
                StationButton.action("dispatch", "Double Dispatch", "ghost of a hit", p -> ItemFx.ghost(dummy(p, 5, 0, 60), ItemTuning.DISPATCH_DELAY, true)),
                StationButton.action("recursion", "Recursion", "it comes again", p -> ItemFx.ghost(dummy(p, 5, 0, 60), ItemTuning.RECURSION_DELAY, false)),
                StationButton.action("lance", "Last Token", "the last shot", p -> ItemFx.lance(p, dummy(p, 9, 0, 40))),
                StationButton.action("flush", "Flush", "spun out", p -> ItemFx.flush(p.serverLevel(), ahead(p, 6, 0.9), ItemTuning.FLUSH_RADIUS)),
                StationButton.action("crescent", "Follow-Through", "a wave goes out", p -> ItemFx.crescent(p.serverLevel(), ahead(p, 1, 1),
                        ahead(p, 2.5 + ItemTuning.FOLLOW_LENGTH, 1), ItemTuning.FOLLOW_WIDTH)),
                StationButton.action("throttle", "Thermal Throttle", "softer", p -> ItemFx.throttle(dummy(p, 4, 0, 40))),
                StationButton.action("root", "Root Access", "boss hit", p -> ItemFx.root(dummy(p, 4, 0, 40))),
                StationButton.action("load", "Under Load", "three near", p -> ItemFx.load(p, 3)),
                StationButton.action("parcel", "Package Manager", "a delivery", ItemFx::parcel),
                StationButton.action("wound", "Bleed: a wound", "beats and trail", ItemFxStation::bleeding),
                StationButton.action("segfault", "Segfault spread", "to three others", ItemFxStation::segfault),
                StationButton.action("spots", "Worn flashes", "of what you carry", ItemFxStation::spots),
                StationButton.action("ladder_old", "LADDER: older items", "one of each step", ItemFxStation::olderLadder),
                StationButton.action("backprop", "Backprop", "in, then out", p -> ItemFx.sign(p.serverLevel(), Passive.BACKPROP, ahead(p, 7, 1), ahead(p, 7, 1),
                        ItemTuning.BACKPROP_RADIUS, 1, -1, 0)),
                StationButton.action("descent", "Descent sign", "arrows down", p -> sign(p, Passive.GRADIENT_DESCENT, 6, 0, ItemTuning.DESCENT_RADIUS)),
                StationButton.action("burn_rate", "Burn Rate", "ring of tongues", p -> sign(p, Passive.BURN_RATE, 7, 1, ItemTuning.BURN_RATE_RADIUS)),
                StationButton.action("breaker", "Circuit Breaker", "fence of current", p -> sign(p, Passive.CIRCUIT_BREAKER, 8, 0.9, ItemTuning.BREAKER_RADIUS)),
                StationButton.action("impression", "First Impression", "a small stamp", p -> ItemFx.sign(Passive.FIRST_IMPRESSION, dummy(p, 4, 0, 30))),
                StationButton.action("gaze", "Attention Head", "focusing beam", ItemFxStation::gaze),
                StationButton.action("trace", "Stack Trace", "error lines", p -> ItemFx.sign(Passive.STACK_TRACE, dummy(p, 4, 0, 30))),
                StationButton.action("zero", "Zero-Shot", "crosshair", p -> ItemFx.sign(Passive.ZERO_SHOT, dummy(p, 5, 0, 40))),
                StationButton.action("quick", "Quick Draw", "gold tracer", p -> ItemFx.signFrom(p, Passive.QUICK_DRAW, dummy(p, 8, 0, 30), 1)),
                StationButton.action("warm", "Warm Cache", "a mote", p -> ItemFx.ownSign(p, Passive.WARM_CACHE, ahead(p, 6, 1), ahead(p, 1.2, 1.2), 1, -1, 0)),
                StationButton.action("bug", "Bug Report", "circled cross", p -> {
                    ArmorStand stand = dummy(p, 4, 0, 30);
                    ItemFx.ownSign(p, Passive.BUG_REPORT, stand.position(), stand.position(), 1, stand.getId(), 0);
                }),
                StationButton.action("feedback", "Positive Feedback", "arrows, 1 to 6", p -> {
                    for (int i = 1; i <= 6; i++) {
                        int step = i;
                        DelayedHits.later(i * 8, () -> ItemFx.ownSign(p, Passive.POSITIVE_FEEDBACK, ahead(p, 1.4, 1.2), ahead(p, 1.4, 1.2), 1, -1, step));
                    }
                }),
                StationButton.action("guard_common", "Guard: Common", "thin arc", p -> ItemFx.ownSign(p, Passive.CHECKSUM_RING, p.position(), ahead(p, 6, 1), 0.6, p.getId(), 0)),
                StationButton.action("guard_uncommon", "Guard: Uncommon", "a pane", p -> ItemFx.ownSign(p, Passive.FIREWALL_BRACELET, p.position(), ahead(p, 6, 1), 0.6, p.getId(), 0)),
                StationButton.action("balance", "Load Balancer", "thicker each jump", ItemFxStation::balance),
                StationButton.action("fine", "Fine-Tune", "full strength", p -> {
                    ArmorStand stand = dummy(p, 4, 0, 30);
                    ItemFx.ownSign(p, Passive.FINE_TUNE, stand.position().add(0, 1, 0), stand.position(), 1, stand.getId(), 0);
                }),
                StationButton.action("hot", "Hot Reload", "arrows chase", p -> ItemFx.sign(Passive.HOT_RELOAD, dummy(p, 4, 0, 30))),
                StationButton.action("rollback", "Rollback", "runs backwards", p -> sign(p, Passive.ROLLBACK, 6, 0, 0)),
                StationButton.action("failover", "Failover Necklace", "a dome", p -> ItemFx.sign(Passive.FAILOVER_NECKLACE, dummy(p, 5, 0, 40))),
                StationButton.action("feeder", "Chain of Thought", "feeder, then chain", ItemFxStation::feeder),
                StationButton.action("luck", "Lucky Seed", "a roll it saved", p -> moment(p, Passive.LUCKY_SEED, false)),
                StationButton.action("confidence", "High Confidence", "a crit it gave", p -> moment(p, Passive.HIGH_CONFIDENCE, false)),
                StationButton.action("limit", "Token Limit", "a crit it gave", p -> moment(p, Passive.TOKEN_LIMIT, true)),
                StationButton.action("marks", "All head marks", "on one enemy", ItemFxStation::marks),
                StationButton.action("stand_in", "Running stand-in", "flashes while it moves", p -> {
                    Vec3 middle = ahead(p, 5, 0), side = Vec3.directionFromRotation(0, p.getYRot() + 90).scale(4);
                    ItemFx.standIn(p, middle.subtract(side), middle.add(side));
                }));
    }

    private static void sign(ServerPlayer player, Passive item, double far, double up, double size) {
        ItemFx.sign(player.serverLevel(), item, ahead(player, far, up), ahead(player, far, up), size, 1, -1, 0);
    }

    /** The same row with items from before 2.0: Stack Trace, Burn Rate, Circuit Breaker, Blast Radius. */
    private static void olderLadder(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90), middle = ahead(player, 11, 1);
        ArmorStand common = dummy(player, 11, 0, 60);
        common.teleportTo(middle.x - side.x * 9, player.getY(), middle.z - side.z * 9);
        ItemFx.sign(Passive.STACK_TRACE, common);
        Vec3 burn = middle.add(side.scale(-5)), breaker = middle.add(side.scale(0.5));
        ItemFx.sign(player.serverLevel(), Passive.BURN_RATE, burn, burn, ItemTuning.BURN_RATE_RADIUS, 1, -1, 0);
        ItemFx.sign(player.serverLevel(), Passive.CIRCUIT_BREAKER, breaker, breaker, ItemTuning.BREAKER_RADIUS, 1, -1, 0);
        ItemFx.blast(player.serverLevel(), middle.add(side.scale(8)), ItemTuning.BLAST_RADIUS, 0.6);
    }

    /** On one, then over to another, focusing as it goes; then let go. */
    private static void gaze(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        ArmorStand first = dummy(player, 9, 0, 110), second = dummy(player, 9, 0, 110);
        first.teleportTo(first.getX() - side.x * 2.5, first.getY(), first.getZ() - side.z * 2.5);
        second.teleportTo(second.getX() + side.x * 2.5, second.getY(), second.getZ() + side.z * 2.5);
        DelayedHits.repeat(ItemFx.GAZE_AGAIN, 30, i -> {
            ItemFx.gaze(player, i < 15 ? first : second, Math.min(1, (i % 15) / 10.0));
            return true;
        });
    }

    /** The flash on the worn item, if it is carried, and its mark on a stand. */
    private static void moment(ServerPlayer player, Passive item, boolean heavy) {
        ItemFx.spot(player, item, heavy);
        ItemFx.mark(player, item, dummy(player, 5, 0, 40));
    }

    /** Every mark that goes over a head, on one, for a few seconds. */
    private static void marks(ServerPlayer player) {
        ArmorStand stand = dummy(player, 4, 0, 100);
        DelayedHits.repeat(8, 10, i -> {
            ItemFx.sign(Passive.STACK_TRACE, stand);
            ItemFx.ownSign(player, Passive.BUG_REPORT, stand.position(), stand.position(), 1, stand.getId(), 0);
            ItemFx.mark(player, Passive.LUCKY_SEED, stand);
            ItemFx.mark(player, Passive.HIGH_CONFIDENCE, stand);
            ItemFx.throttle(stand);
            ItemFx.root(stand);
            return true;
        });
    }

    /** Stands in a row, and a bolt that goes down it, thicker each time. */
    private static List<ArmorStand> row(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        List<ArmorStand> row = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            ArmorStand stand = dummy(player, 8 + (i % 2) * 2, 0, 60);
            stand.teleportTo(stand.getX() + side.x * (i - 2) * 2.5, stand.getY(), stand.getZ() + side.z * (i - 2) * 2.5);
            row.add(stand);
        }
        return row;
    }

    private static void balance(ServerPlayer player) {
        List<ArmorStand> row = row(player);
        for (int i = 0; i + 1 < row.size(); i++) {
            int jump = i;
            DelayedHits.later(5 + i * ItemTuning.THOUGHT_DELAY, () -> ItemFx.balancedBolt(player.serverLevel(), row.get(jump), row.get(jump + 1), jump));
        }
    }

    private static void feeder(ServerPlayer player) {
        List<ArmorStand> row = row(player);
        DelayedHits.later(5, () -> ItemFx.boltFrom(player, Passive.CHAIN_OF_THOUGHT, row.getFirst(), false));
        for (int i = 0; i + 1 < row.size(); i++) {
            int jump = i;
            DelayedHits.later(5 + (i + 1) * ItemTuning.THOUGHT_DELAY, () -> ItemFx.bolt(player.serverLevel(), row.get(jump), row.get(jump + 1)));
        }
    }

    /** One effect of each tier side by side, the Common on the left. */
    private static void ladder(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90), middle = ahead(player, 11, 1);
        ArmorStand common = dummy(player, 11, 0, 60);
        common.teleportTo(middle.x - side.x * 9, player.getY(), middle.z - side.z * 9);
        ItemFx.ignite(player.serverLevel(), common);
        ItemFx.flush(player.serverLevel(), middle.add(side.scale(-4.5)), 2);
        ItemFx.bloodBurst(player.serverLevel(), middle.add(side.scale(0.5)), ItemTuning.SEGFAULT_RADIUS);
        ItemFx.cascade(player.serverLevel(), middle.add(side.scale(8)), ItemTuning.CASCADE_RADIUS, 1);
    }

    private static void salvo(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90), goal = ahead(player, 14, 1);
        for (int n = 0; n < ItemTuning.FAN_BOLTS; n++) {
            double lean = n - (ItemTuning.FAN_BOLTS - 1) / 2.0;
            DelayedHits.later(1 + n * ItemTuning.FAN_DELAY, () -> {
                ItemFx.spot(player, Passive.FAN_OUT, true);
                int id = ItemFx.newMissile();
                Vec3[] at = {player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(-0.4)).add(0, 1.6, 0)};
                Vec3[] way = {side.scale(0.3 * lean).add(0, 0.6, 0)};
                DelayedHits.repeat(1, ItemTuning.SEEK_TICKS, i -> {
                    Vec3 to = goal.subtract(at[0]);
                    double fast = Math.min(ItemTuning.SEEK_SPEED * 0.7, way[0].length() + 0.08);
                    if (i >= ItemTuning.SEEK_RISES && to.length() <= fast) {
                        ItemFx.missile(player.serverLevel(), id, at[0], goal, true, player, Passive.FAN_OUT);
                        ItemFx.missileHit(player.serverLevel(), id, goal, true);
                        return false;
                    }
                    way[0] = i >= ItemTuning.SEEK_RISES ? way[0].normalize().lerp(to.normalize(), Math.min(1, 0.2 + 0.05 * (i - ItemTuning.SEEK_RISES))).normalize().scale(fast)
                            : way[0].scale(0.85);
                    Vec3 next = at[0].add(way[0]);
                    ItemFx.missile(player.serverLevel(), id, at[0], next, true, player, Passive.FAN_OUT);
                    at[0] = next;
                    return true;
                });
            });
        }
    }

    private static void broadcast(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        for (int i = -1; i <= 1; i++) {
            ArmorStand stand = dummy(player, 7, 0, 60);
            stand.teleportTo(stand.getX() + side.x * i * 3, stand.getY(), stand.getZ() + side.z * i * 3);
            DelayedHits.repeat(ItemTuning.STORM_EVERY, 3, beat -> {
                ItemFx.boltFrom(player, Passive.BROADCAST_STORM, stand, true);
                return true;
            });
        }
    }

    private static void surge(ServerPlayer player) {
        Vec3 at = ahead(player, 9, 1.6);
        Vec3 cloud = ItemFx.cloudOver(player.serverLevel(), at);
        ItemFx.surge(player.serverLevel(), at, cloud, ItemTuning.SURGE_RANGE, ItemTuning.SURGE_TICKS);
        ArmorStand stand = dummy(player, 12, 0, ItemTuning.SURGE_TICKS + 10);
        DelayedHits.repeat(ItemTuning.SURGE_EVERY, ItemTuning.SURGE_TICKS / ItemTuning.SURGE_EVERY, i -> {
            ItemFx.heavyBolt(player.serverLevel(), cloud, stand);
            return true;
        });
    }

    /** One that bleeds more and more and walks, so that the trail shows. */
    private static void bleeding(ServerPlayer player) {
        ArmorStand stand = dummy(player, 5, 0, 140);
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        stand.teleportTo(stand.getX() - side.x * 3, stand.getY(), stand.getZ() - side.z * 3);
        for (int i = 0; i < 4; i++) DelayedHits.later(1 + i * 25, () -> Statuses.bleed(null, stand, Passive.MEMORY_LEAK.source, 0.01, 6, 2));
        DelayedHits.repeat(1, 120, i -> {
            if (stand.isRemoved()) return false;
            stand.teleportTo(stand.getX() + side.x * 0.05, stand.getY(), stand.getZ() + side.z * 0.05);
            return true;
        });
    }

    private static void segfault(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90), at = ahead(player, 8, 1);
        ItemFx.bloodBurst(player.serverLevel(), at, ItemTuning.SEGFAULT_RADIUS);
        for (int i = -1; i <= 1; i++) {
            ArmorStand stand = dummy(player, i == 0 ? 11 : 8, 0, 80);
            stand.teleportTo(stand.getX() + side.x * i * 3, stand.getY(), stand.getZ() + side.z * i * 3);
            ItemFx.bloodLink(player.serverLevel(), at, stand);
        }
    }

    /** A flash on each worn model that has one, to see where they sit. Switch to third person. */
    private static void spots(ServerPlayer player) {
        Passive[] items = {Passive.WEBHOOK, Passive.FAN_OUT, Passive.MEMORY_LEAK, Passive.CHAIN_OF_THOUGHT, Passive.BROADCAST_STORM, Passive.WARM_BOOT_BAND, Passive.COLD_BOOT_BAND, Passive.BLAST_RADIUS,
                Passive.CRITICAL_PATH, Passive.OVERHEAT, Passive.STATIC_CHARGE, Passive.POWER_SURGE, Passive.JUMP_TABLE, Passive.TERMINAL_VELOCITY};
        for (int i = 0; i < items.length; i++) {
            Passive item = items[i];
            DelayedHits.later(1 + i * 12, () -> ItemFx.spot(player, item, true));
        }
    }

    /** An armour stand to show a state on, gone again after {@code ticks}. */
    private static ArmorStand dummy(ServerPlayer player, double far, double up, int ticks) {
        Vec3 at = ahead(player, far, up);
        ArmorStand stand = new ArmorStand(player.serverLevel(), at.x, at.y, at.z);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        player.serverLevel().addFreshEntity(stand);
        DelayedHits.later(ticks, stand::discard);
        return stand;
    }

    private static void zap(ServerPlayer player) {
        ArmorStand from = dummy(player, 5, 0, 40), to = dummy(player, 7, 0, 40);
        to.teleportTo(to.getX() + 2, to.getY(), to.getZ());
        Statuses.hold(null, from, Status.SHOCK, 40, 1);
        DelayedHits.later(10, () -> ItemFx.zap(player.serverLevel(), from, to));
    }

    private static void chills(ServerPlayer player) {
        ArmorStand stand = dummy(player, 4, 0, 160);
        for (int i = 0; i < 4; i++) DelayedHits.later(1 + i * 20, () -> Statuses.chill(null, stand, 1));
    }

    private static void turn(ServerPlayer player) {
        Vec3 at = ahead(player, 7, 1.2), side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        int first = ItemFx.newMissile(), second = ItemFx.newMissile();
        DelayedHits.repeat(1, 6, i -> {
            ItemFx.missile(player.serverLevel(), first, at.add(side.scale(-6 + i)), at.add(side.scale(-5 + i)));
            if (i < 5) return true;
            ItemFx.missileHit(player.serverLevel(), first, at);
            ItemFx.turn(player.serverLevel(), at, new Vec3(0, 0.35, 0).add(side.scale(0.3)));
            DelayedHits.repeat(1, 8, j -> {
                ItemFx.missile(player.serverLevel(), second, at.add(side.scale(j * 0.5)).add(0, j * 0.45, 0), at.add(side.scale(j * 0.5 + 0.5)).add(0, j * 0.45 + 0.45, 0));
                return true;
            });
            return true;
        });
    }

    /** So far ahead of their feet, whichever way they face, and {@code up}. */
    private static Vec3 ahead(ServerPlayer player, double far, double up) {
        return player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(far)).add(0, up, 0);
    }

    private static void impact(ServerPlayer player, HitTag tag) {
        ItemFx.impact(player.serverLevel(), ahead(player, 3, 1.2), 1 << tag.ordinal());
    }

    private static void lightning(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        Vec3[] spot = {ahead(player, 4, 1.2), ahead(player, 7, 1.2).add(side.scale(3)), ahead(player, 9, 2).add(side.scale(-2)), ahead(player, 12, 1.2).add(side)};
        for (int i = 0; i + 1 < spot.length; i++) {
            Vec3 from = spot[i], to = spot[i + 1];
            DelayedHits.later(1 + i * ItemTuning.THOUGHT_DELAY, () -> {
                ItemFx.bolt(player.serverLevel(), from, to);
                ItemFx.impact(player.serverLevel(), to, 1 << HitTag.LIGHTNING.ordinal());
            });
        }
    }

    /** From beside them up and over to a point ahead, much as the real ones fly. */
    private static void missiles(ServerPlayer player, int count) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90), way = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 goal = ahead(player, 14, 1);
        for (int n = 0; n < count; n++) {
            int id = ItemFx.newMissile();
            double lean = (n % 2 == 0 ? 1 : -1) * (2.5 + n / 2);
            Vec3 from = player.position().add(side.scale(lean * 0.6)).add(way.scale(2)).add(0, 1.4, 0);
            Vec3[] at = {from}, speed = {side.scale(lean * 0.12).add(0, 0.6, 0)};
            DelayedHits.repeat(1, ItemTuning.SEEK_TICKS, i -> {
                Vec3 to = goal.subtract(at[0]);
                if (i >= ItemTuning.SEEK_RISES) {
                    double fast = Math.min(ItemTuning.SEEK_SPEED * 0.7, speed[0].length() + 0.08);
                    if (to.length() <= fast) {
                        ItemFx.missile(player.serverLevel(), id, at[0], goal);
                        ItemFx.missileHit(player.serverLevel(), id, goal);
                        return false;
                    }
                    double sharp = Math.min(1, 0.2 + 0.05 * (i - ItemTuning.SEEK_RISES));
                    speed[0] = speed[0].normalize().lerp(to.normalize(), sharp).normalize().scale(fast);
                } else {
                    speed[0] = speed[0].scale(0.85);
                }
                Vec3 next = at[0].add(speed[0]);
                ItemFx.missile(player.serverLevel(), id, at[0], next);
                at[0] = next;
                return true;
            });
        }
    }
}
