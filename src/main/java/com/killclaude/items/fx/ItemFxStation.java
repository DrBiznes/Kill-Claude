package com.killclaude.items.fx;

import com.killclaude.combat.HitTag;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.items.ItemTuning;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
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
                }));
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
