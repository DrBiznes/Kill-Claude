package com.killclaude.items.fx;

import com.killclaude.combat.HitTag;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.items.ItemTuning;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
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
                StationButton.action("frost", "Ice shards", "Cold Boot Band", p -> ItemFx.frost(p.serverLevel(), ahead(p, 4, 0), 1.2)),
                StationButton.action("wave_blast", "Small shockwave", "Blast Radius", p -> ItemFx.shockwave(p.serverLevel(), ahead(p, 6, 1), ItemTuning.BLAST_RADIUS, 0.3)),
                StationButton.action("wave_cascade", "Big shockwave", "Cascading Failure", p -> ItemFx.shockwave(p.serverLevel(), ahead(p, 7, 1), ItemTuning.CASCADE_RADIUS, 1)),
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
                StationButton.action("checkpoint", "Checkpoint", "room cleared", p -> ItemFx.heal(p, p.position(), 1)),
                StationButton.action("payload", "Payload blast", "shockwave and more", p -> {
                    Vec3 at = ahead(p, 7, 1);
                    ItemFx.shockwave(p.serverLevel(), at, ItemTuning.BLAST_RADIUS + ItemTuning.PAYLOAD_REACH, 0.3);
                    ItemFx.payload(p.serverLevel(), at, ItemTuning.BLAST_RADIUS + ItemTuning.PAYLOAD_REACH);
                }));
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
