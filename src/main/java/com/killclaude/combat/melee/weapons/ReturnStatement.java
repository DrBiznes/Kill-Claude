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
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Uncommon heavy: a great axe that is hurled, chews where it stops for as long as RMB is held, and comes back with what it caught. */
@KitWeapon
public final class ReturnStatement extends MeleeWeapon {
    public static final double REACH = 3.7, ARC = 140, DOWN_ARC = 80;
    public static final double SWING = 42, DOWN = 54;
    public static final int SWING_TICKS = 18, SWING_LANDS = 6, DOWN_TICKS = 24, DOWN_LANDS = 8;
    public static final double THROW = 13, OUT_DAMAGE = 34, BACK_DAMAGE = 34, CHEW = 12, WIDE = 2.2, BROUGHT = 2.4;
    public static final int OUT = 8, HANG_MOST = 30, CHEW_EVERY = 7, BACK = 9, RECHARGE = 160;
    private static final double SIZE = 1.15;

    @Override
    public String id() {
        return "return_statement";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.HEAVY;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 0.7,
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_RIGHT).way(Hit.Way.FROM_RIGHT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(5),
                Hit.sweep(REACH, ARC, SWING, SWING_TICKS, Move.SLAB_LEFT).way(Hit.Way.FROM_LEFT).lands(SWING_LANDS).push(0.9, 0.2).hitStop(5),
                Hit.sweep(REACH, DOWN_ARC, DOWN, DOWN_TICKS, Move.SLAB_DOWN).way(Hit.Way.DOWN).lands(DOWN_LANDS).push(0.5, 0.5).hitStop(6));
    }

    @Override
    public Special special() {
        return new Hurl(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a great axe that can be hurled thirteen blocks, spins there while the button is held, and comes back dragging light enemies to its owner";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWING, DOWN}, "more",
                new double[] {THROW, OUT_DAMAGE, CHEW, HANG_MOST / 20.0, BACK_DAMAGE, RECHARGE / 20.0});
    }

    /** The axe in the air: blade, the turned arrow and the shaft. */
    private static final String[] AXE = {
            "......cc..........",
            "....cbbkkkkkkk....",
            "..cbbekkkkkkkkk...",
            ".cbeekk.....kkk...",
            "cbbek........kk...",
            "cbek......ccccccc.",
            "cbek.......cbbbc..",
            "cbbek.......cbc...",
            ".cbeek..kk...c....",
            "..cbbekkk.........",
            "....cbbek.........",
            "......cck.........",
            "........k.........",
            "........k.........",
            "........k.........",
            "........e.........",
            "........k.........",
            "........e.........",
            "........b........."};

    @Override
    public Map<String, PixelArt> art() {
        Map<String, PixelArt> out = new HashMap<>();
        // By quarters of a turn: where it hangs it goes round in four crisp steps.
        String[] turned = AXE;
        for (int i = 0; i < 4; i++) {
            out.put("axe" + i, new PixelArt(turned));
            turned = turn(turned);
        }
        // Return: the key's arrow, shown where the axe turns round.
        out.put("enter", new PixelArt(
                "...........kkk",
                "...........kck",
                "....kk.....kck",
                "...kck.....kck",
                "..kcckkkkkkkck",
                ".kcccccccccccck",
                "..kcckkkkkkkkkk",
                "...kck.........",
                "....kk........."));
        return out;
    }

    /** A quarter turn clockwise. */
    private static String[] turn(String[] rows) {
        int high = rows.length, wide = rows[0].length();
        String[] out = new String[wide];
        for (int y = 0; y < wide; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < high; x++) row.append(rows[high - 1 - x].charAt(y));
            out[y] = row.toString();
        }
        return out;
    }

    /** Where the axe is on its way. */
    private static final class Flight {
        Vec3 from, turn, at;
        /** The tick it began to hang and to come back, or -1. */
        int hangs = -1, returns = -1;
        final Set<Integer> passed = new HashSet<>();
    }

    private static void mark(ItemStack stack, boolean away) {
        if (away) stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1));
        else stack.remove(DataComponents.CUSTOM_MODEL_DATA);
    }

    private static final class Hurl implements Special {
        private final ReturnStatement me;
        private final Map<UUID, Flight> flights = new HashMap<>();

        Hurl(ReturnStatement me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The hand is empty: LMB has nothing to swing. */
        @Override
        public boolean pressed(ServerPlayer player, Use use) {
            return true;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            if (use.age == 0) {
                Flight f = new Flight();
                flights.put(player.getUUID(), f);
                Vec3 eye = player.getEyePosition().add(0, -0.4, 0), want = eye.add(player.getLookAngle().scale(THROW));
                var wall = player.level().clip(new ClipContext(eye, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                f.turn = wall.getType() == HitResult.Type.MISS ? want : wall.getLocation().subtract(player.getLookAngle().scale(0.5));
                // Looking a little down must not bury it: it flies no lower than the waist unless thrown down steeply.
                if (player.getXRot() < 25) f.turn = new Vec3(f.turn.x, Math.max(f.turn.y, player.getY() + 1), f.turn.z);
                f.from = f.at = eye.add(player.getLookAngle().scale(0.8));
                mark(player.getMainHandItem(), true);
                MeleeItem.show(player, Move.JAVELIN, 1, Vec3.ZERO, 0);
                KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 1, 0.7f);
            }
            Flight f = flights.get(player.getUUID());
            if (f == null) return false;
            use.done = true;
            Vec3 next;
            boolean chews = false;
            if (use.age < OUT) {
                next = f.from.lerp(f.turn, (use.age + 1.0) / OUT);
            } else if (f.returns < 0 && held && use.age < OUT + HANG_MOST) {
                if (f.hangs < 0) {
                    f.hangs = use.age;
                    UncommonFx.sprite(player.serverLevel(), me.palette(), Fx.art(me, "enter"), f.turn.add(0, 1.6, 0), 0.6, 0.3, 14);
                }
                next = f.turn;
                chews = (use.age - f.hangs) % CHEW_EVERY == CHEW_EVERY - 1;
            } else {
                if (f.returns < 0) {
                    f.returns = use.age;
                    f.passed.clear();
                    if (f.hangs < 0) UncommonFx.sprite(player.serverLevel(), me.palette(), Fx.art(me, "enter"), f.turn.add(0, 1.6, 0), 0.6, 0.3, 14);
                    KitFx.sound(player, SoundEvents.TRIDENT_RETURN, 1.4f, 0.8f);
                }
                double part = (use.age - f.returns + 1.0) / BACK;
                next = f.turn.lerp(player.getEyePosition().add(0, -0.5, 0), Math.min(1, part));
            }
            boolean hanging = f.hangs >= 0 && f.returns < 0;
            if (!hanging) UncommonFx.spin(player.serverLevel(), me.palette(), Fx.art(me, "axe0"), seen(player, f.at), seen(player, next), size(player, next), 2);
            // Where it hangs it is drawn whole and sharp, a quarter turned every other tick.
            else if (use.age % 2 == 0) UncommonFx.hover(player.serverLevel(), me.palette(), Fx.art(me, "axe" + use.age / 2 % 4), seen(player, next), size(player, next), 3, -1);
            if (use.age % 3 == 0) KitFx.sound(player.serverLevel(), next, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 0.6f);
            boolean back = f.returns >= 0;
            if (chews) {
                UncommonFx.slash(player.serverLevel(), me.palette(), -1, next.add(0, -0.3, 0), use.way, 2.0, 360, Fx.Way.ROUND, false, 7);
                UncommonFx.burst(player.serverLevel(), me.palette(), next, 8, 1.8, 9);
                UncommonFx.ring(player.serverLevel(), me.palette(), Kit.ground(player, next), 2, 7);
                for (LivingEntity target : Kit.around(player, Kit.ground(player, next), 2)) {
                    Kit.hurt(player, weapon, target, CHEW, 0, 0, 1);
                    Kit.pull(target, f.turn, 0.2);
                }
            } else if (f.hangs < 0 || back) {
                for (LivingEntity target : Kit.line(player, f.at, next, WIDE)) {
                    if (!f.passed.add(target.getId())) continue;
                    Kit.hurt(player, weapon, target, back ? BACK_DAMAGE : OUT_DAMAGE, back ? 0 : 0.3, 0.05, 3);
                    UncommonFx.burst(player.serverLevel(), me.palette(), target.getBoundingBox().getCenter(), 10, 1.2, 9);
                    KitFx.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 0.8f);
                }
            }
            if (back) bring(player, f);
            f.at = next;
            if (back && use.age - f.returns >= BACK - 1) {
                KitFx.sound(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 1.4f, 0.8f);
                return false;
            }
            return true;
        }

        /** How near the axe is to its thrower, 1 in their hand and 0 from seven blocks on. */
        private static double near(ServerPlayer player, Vec3 at) {
            return Math.max(0, Math.min(1, 1 - at.distanceTo(player.getEyePosition()) / 7));
        }

        /** Only where it is drawn: under the line of sight and, all the way out, to the throwing side of it, so the crosshair stays clear. */
        private static Vec3 seen(ServerPlayer player, Vec3 at) {
            double near = near(player, at);
            Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
            return at.add(right.scale(1.25)).add(0, -0.55 - 0.25 * near, 0);
        }

        private static double size(ServerPlayer player, Vec3 at) {
            return SIZE * (1 - 0.6 * near(player, at));
        }

        /** What it cut on the way back comes along, to just in front of its owner. */
        private void bring(ServerPlayer player, Flight f) {
            Vec3 to = player.position().add(KitTargeting.horizontalLook(player).scale(BROUGHT));
            for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(THROW + 4), e -> f.passed.contains(e.getId()))) {
                if (target.distanceToSqr(player) > BROUGHT * BROUGHT) Kit.pull(target, to, 0.9);
            }
        }

        @Override
        public void end(ServerPlayer player) {
            flights.remove(player.getUUID());
            for (ItemStack stack : player.getInventory().items) if (stack.getItem() instanceof MeleeItem item && item.id().getPath().equals(me.id())) mark(stack, false);
        }

        /** Gone in the middle of a throw: the axe is in their hand again when they come back. */
        @Override
        public void forget(ServerPlayer player) {
            end(player);
        }

        @Override
        public void clear() {
            flights.clear();
        }
    }
}
