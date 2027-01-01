package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.UncommonFx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.motion.Motions;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Uncommon polearm: a staff with an iron weight. Its trick is to pole vault over them and come down weight first, harder the further. */
@KitWeapon
public final class Counterweight extends MeleeWeapon {
    public static final double REACH = 4.0, ARC = 150, BLOW = 23, TURN = 30;
    public static final int BLOW_TICKS = 10, TURN_TICKS = 13;
    public static final double UP = 0.95, AHEAD = 0.6, DOWN = 1.4;
    public static final double SLAM = 36, SLAM_MOST = 60, SLAM_RADIUS = 4.5, STUN_RADIUS = 2.5;
    /** A fall up to this far adds nothing, which a vault over flat ground stays within; each block beyond adds so much. */
    public static final double FREE_FALL = 6, PER_BLOCK = 5;
    public static final int LEFT_THE_FLOOR = 6, DIVE = 11, GIVE_UP = 60, STUN = 20, RECHARGE = 200;

    @Override
    public String id() {
        return "counterweight";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.POLEARMS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 0.85,
                Hit.sweep(REACH, ARC, BLOW, BLOW_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.6, 0.15).hitStop(3),
                Hit.sweep(REACH, ARC, BLOW, BLOW_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.6, 0.15).hitStop(3),
                Hit.sweep(REACH + 0.2, 360, TURN, TURN_TICKS, Move.POLE_ROUND).push(1.0, 0.3).step(0.15).hitStop(4));
    }

    @Override
    public Special special() {
        return new Vault();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA, BuildTag.AIR);
    }

    @Override
    public String fact() {
        return "a weighted staff that knocks enemies far, and can pole vault its holder high over them and slam down, harder from a higher fall, stunning those at the middle";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, BLOW, TURN}, "more", new double[] {SLAM, SLAM_MOST, RECHARGE / 20.0});
    }

    /** What the slam does after falling this far from the top of the vault. */
    public static double slam(double fallen) {
        return Math.min(SLAM_MOST, SLAM + Math.max(0, fallen - FREE_FALL) * PER_BLOCK);
    }

    /** By the client's word, or by there being something right under the feet. */
    private static boolean grounded(ServerPlayer player) {
        return player.onGround() || !player.serverLevel().noCollision(player, player.getBoundingBox().move(0, -0.1, 0));
    }

    private final class Vault implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            ServerLevel level = player.serverLevel();
            player.resetFallDistance();
            if (use.age == 0) {
                // use.before keeps the highest point of the flight.
                use.before = player.position();
                // The body vaults; the hands stay as they are, so that the staff is not across the eyes. LANDED only shakes and carries.
                Motions.play(player, Move.VAULT.motion(), 0);
                MeleeItem.show(player, Move.LANDED, 1, use.way.scale(AHEAD).add(0, UP, 0), 0);
                Vec3 foot = player.position().add(use.way.scale(1.2));
                UncommonFx.ring(level, palette(), foot, 1.6, 8);
                UncommonFx.thrust(level, palette(), foot.add(0, 0.1, 0), foot.add(use.way.scale(1.5)).add(0, 3, 0), 9);
                Fx.rubble(level, foot, use.way.scale(-1), 2.2, 200, 7, Fx.floor(level, foot), 22);
                KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 1, 0.7f);
                return true;
            }
            if (player.getY() > use.before.y) use.before = player.position();
            if (use.age == DIVE && !grounded(player)) {
                MeleeItem.show(player, Move.PLUNGE, 1, new Vec3(0, -DOWN, 0), 0);
                KitFx.sound(player, SoundEvents.MACE_SMASH_AIR, 1, 0.8f);
            }
            if (use.age < LEFT_THE_FLOOR || !grounded(player)) return use.age < GIVE_UP;
            land(player, weapon, use, slam(use.before.y - player.getY()));
            return false;
        }

        private void land(ServerPlayer player, MeleeItem weapon, Use use, double damage) {
            ServerLevel level = player.serverLevel();
            Vec3 middle = player.position();
            if (use.age < DIVE) MeleeItem.show(player, Move.PLUNGE, 1, Vec3.ZERO, 0);
            MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
            UncommonFx.ring(level, palette(), middle, SLAM_RADIUS, 10);
            Fx.rubble(level, middle, use.way, SLAM_RADIUS, 360, 30, Fx.floor(level, middle), 28);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + 0.35;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                UncommonFx.crack(level, palette(), middle.add(out.scale(0.8)), middle.add(out.scale(SLAM_RADIUS)), 20);
                // Only a drop from above throws the floor up in teeth.
                if (damage > SLAM) UncommonFx.spikes(level, palette(), middle.add(out.scale(3)), middle.add(out.scale(SLAM_RADIUS)), 1.1, 2, 14);
            }
            UncommonFx.burst(level, palette(), middle.add(0, 0.4, 0), 24, 3.5, 14);
            for (LivingEntity target : Kit.around(player, middle, SLAM_RADIUS)) {
                Kit.hurt(player, weapon, target, damage, 0.5, 0.3, 5);
                if (target.distanceToSqr(middle) <= STUN_RADIUS * STUN_RADIUS) Kit.stun(player, target, STUN);
                else Kit.launch(target, 0.5);
            }
            KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.9f);
            KitFx.sound(player, SoundEvents.ANVIL_LAND, 0.5f, 0.6f);
        }

        /** Put away in the air, the fall that is left still hurts nobody. */
        @Override
        public void end(ServerPlayer player) {
            if (grounded(player)) return;
            player.resetFallDistance();
            Lingering.start(player, "counterweight_fall", GIVE_UP, age -> {
                player.resetFallDistance();
                return !grounded(player);
            });
        }

        @Override
        public void forget(ServerPlayer player) {
            Lingering.stop(player, "counterweight_fall");
        }
    }
}
