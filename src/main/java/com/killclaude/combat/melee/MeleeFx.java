package com.killclaude.combat.melee;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.Swipe;
import com.killclaude.combat.melee.kit.UncommonFx;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The light and the noise of a hit, for everyone to see. It is drawn where it reaches. */
final class MeleeFx {
    private MeleeFx() {}

    /**
     * The trail of a hit of the chain, in the weapon's colours ({@link #palette}). A higher tier's is grander by itself: a Rare one flings
     * pixels off its end, a Legendary one has a second, wider blade of light behind it.
     */
    static void hit(ServerPlayer player, MeleeItem weapon, Hit hit, float pitch, boolean full) {
        Palette c = palette(weapon);
        Tier tier = ItemTiers.byRarity(new ItemStack(weapon).getRarity());
        if (tier == Tier.UNCOMMON && !UncommonFx.marking()) {
            UncommonFx.marked(() -> hit(player, weapon, hit, pitch, full));
            return;
        }
        boolean rare = tier.ordinal() >= Tier.RARE.ordinal(), legendary = tier == Tier.LEGENDARY;
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        MeleeWeapon own = MeleeWeapons.get(weapon.id().getPath());
        if (own != null && own.drawsSwing(player, hit)) return;
        if (tier == Tier.COMMON) {
            plain(player, own == null ? swipe(weapon) : own.swipe(), hit, pitch, full);
            return;
        }
        if (tier == Tier.RARE) {
            RareMeleeFx.hit(player, c, hit, pitch, full);
            return;
        }
        if (hit.shape == Hit.Shape.THRUST) {
            Fx.thrust(player, c, hit.reach);
            Vec3 tip = player.getEyePosition().add(0, -0.45, 0).add(player.getLookAngle().scale(hit.reach));
            if (rare) Fx.burst(level, c, tip, legendary ? 14 : 7, legendary ? 1.4 : 0.8, 9);
            if (legendary) Fx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.8)), 1.4, 9);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, pitch + (hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
            return;
        }
        boolean heavy = hit.hitStop > 3;
        Fx.Way way = Fx.way(hit.way);
        Fx.slash(player, c, hit.reach, hit.way == Hit.Way.DOWN ? 0 : hit.width, way, heavy);
        if (legendary) {
            double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
            Fx.slash(level, c, player.getId(), player.position().add(0, height - 0.3, 0), ahead, hit.reach * 1.2,
                    hit.way == Hit.Way.DOWN ? 0 : hit.width, way, false, 12);
        }
        Vec3 end = player.position().add(ahead.scale(hit.reach * 0.85)).add(0, 0.9, 0);
        if (rare) Fx.burst(level, c, end, legendary ? 14 : 6, legendary ? 1.6 : 0.9, 10);
        if (hit.way == Hit.Way.DOWN) {
            Fx.crack(level, c, player.position().add(ahead.scale(1.2)), player.position().add(ahead.scale(hit.reach)), full ? 22 : 14);
            for (double d = 1.5; d <= hit.reach; d += 1.4) dig(level, player.position().add(ahead.scale(d)), full ? 14 : 6);
            if (full) Fx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.7)), 2.2, 10);
            KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, pitch);
    }

    /** A Common weapon's hit: the swing and nothing else, but for crumbs where one comes down on the floor. */
    private static void plain(ServerPlayer player, Swipe swipe, Hit hit, float pitch, boolean full) {
        boolean thrust = hit.shape == Hit.Shape.THRUST;
        Fx.swipe(player, swipe, hit.reach, thrust ? Fx.Way.FROM_RIGHT : Fx.way(hit.way), hit.hitStop > 3);
        if (!thrust && hit.way == Hit.Way.DOWN) {
            dig(player.serverLevel(), player.position().add(KitTargeting.horizontalLook(player).scale(hit.reach * 0.75)), full ? 14 : 8);
            KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.75f, pitch + (thrust && hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
    }

    /** The drawing of those in {@link MeleeModule} that are Common. */
    private static Swipe swipe(MeleeItem weapon) {
        return switch (weapon.id().getPath()) {
            case "pointer" -> Swipe.SPEAR;
            case "git_pull" -> Swipe.POLE;
            case "backslash" -> Swipe.SABRE;
            case "brute_force" -> Swipe.BLUNT;
            default -> Swipe.SWORD;
        };
    }

    /** The colours of a weapon's swings. Those in files of their own say ({@code MeleeWeapon.palette}). */
    static Palette palette(MeleeItem weapon) {
        String id = weapon.id().getPath();
        MeleeWeapon spec = MeleeWeapons.get(id);
        if (spec != null) return spec.palette();
        return switch (id) {
            case "pointer", "git_pull", "backslash", "brute_force" -> Palette.STEEL;
            case "legacy_code" -> Palette.VENOM;
            case "force_quit" -> Palette.EMBER;
            case "ban_hammer" -> Palette.BLOOD;
            case "singularity" -> Palette.NIGHT;
            default -> Palette.TEAL;
        };
    }

    /** Two cuts across from each other, going round: one pair in as many ticks as until the next. */
    static void round(ServerPlayer player, double reach, int ticks, double turned) {
        ServerLevel level = player.serverLevel();
        for (int side = 0; side < 2; side++) {
            double a = Math.toRadians(turned + side * 180);
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            Fx.slash(level, Palette.TEAL, player.getId(), player.position().add(0, 0.8 + 0.35 * side, 0), way, reach, 90, Fx.Way.FROM_LEFT, false, ticks + 2);
            Fx.burst(level, Palette.TEAL, player.position().add(way.scale(reach * 0.9)).add(0, 0.8 + 0.35 * side, 0), 4, 0.7, 7);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.4f);
    }

    /**
     * The star over the blade, told once at the start: the edges of the world go black, a maw opens on the floor out to everyone it will
     * draw in, and a black sun stands in the sky.
     */
    static void darkening(ServerPlayer player, Vec3 at, Vec3 ahead, double reach, int ticks) {
        ServerLevel level = player.serverLevel();
        Fx.gloom(level, Palette.NIGHT, at, 34, ticks + 24);
        Fx.floorArt(level, Palette.NIGHT, "singularity:maw", Kit.ground(player, at), reach, 7, ticks + 2);
        Fx.sprite(level, Palette.NIGHT, "singularity:sun", at.add(ahead.scale(18)).add(0, 12, 0), 6, -2, ticks + 6);
        Fx.storm(level, Palette.NIGHT, Kit.ground(player, at), reach, ticks);
    }

    /** The star over the blade: it grows in three beats, and what lies about winds in on it. */
    static void star(ServerPlayer player, Vec3 star, double reach, int age, int ticks) {
        ServerLevel level = player.serverLevel();
        double part = age / (double) ticks;
        int beat = ticks / 3;
        if (age % beat == 0 && age / beat < 3) Fx.sprite(level, Palette.NIGHT, "singularity:sun", star, 0.7 + 0.55 * (age / beat), 0.2, beat + 2);
        if (age % 6 == 0) {
            double r = reach * (1 - part * 0.8);
            Fx.orbit(player, Palette.NIGHT, r, 0.5 + part, 10, 8);
            Fx.orbit(player, Palette.NIGHT, r * 0.55, 1.8 + part * 1.5, 6, 8);
        }
        if (age % 4 == 0) {
            double a = age * 2.3;
            // Cracks of light that crawl in along the floor.
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            double out = reach * (1 - part * 0.7);
            Fx.bolt(level, Palette.NIGHT, player.position().add(way.scale(out)).add(0, 0.15, 0), player.position().add(way.scale(out * 0.5)).add(0, 0.15, 0), 0.08, 4);
        }
    }

    /** The blade is down and the star with it: the floor breaks out to the edge of the maw, and great swords come down all round. */
    static void collapsed(ServerPlayer player, Vec3 at, double radius, double reach) {
        ServerLevel level = player.serverLevel();
        Vec3 floor = Kit.ground(player, at);
        Fx.ring(level, Palette.NIGHT, floor, radius, 14);
        Fx.ring(level, Palette.NIGHT, floor, reach, 20);
        Fx.burst(level, Palette.NIGHT, floor.add(0, 0.6, 0), 50, radius, 24);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6 + 0.26;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            Fx.crack(level, Palette.NIGHT, floor.add(way), floor.add(way.scale(reach)), 40);
            Fx.spikes(level, Palette.NIGHT, floor.add(way.scale(4)), floor.add(way.scale(radius + 1)), i % 2 == 0 ? 1.7 : 0.9, 4, 34);
            Fx.bolt(level, Palette.NIGHT, at.add(0, 22, 0), floor.add(way.scale(i % 2 == 0 ? radius : reach * 0.8)), 0.22, 9);
            if (i % 2 == 0) dig(level, floor.add(way.scale(3)), 14);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            Fx.plane(level, Palette.NIGHT, "singularity:blade", floor.add(way.scale(radius + 3.5)), way.scale(-1), 9, Fx.Motion.FALL, 40);
        }
        KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.5f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.5f);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 0.9f, 0.6f);
    }

    /** Crumbs of whatever the floor is there. */
    static void dig(ServerLevel level, Vec3 at, int count) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!floor.isAir()) KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), at.add(0, 0.2, 0), count, 0.25, 0.15);
    }
}
