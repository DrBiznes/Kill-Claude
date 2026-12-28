package com.killclaude.ai;

import com.killclaude.follower.WalkingClaude;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A small thing he does with a line, so that he is there and not only heard. None of them changes a fight, and none leaves anything behind but a cookie. */
public enum Gesture {
    NONE("", 0),
    CHEER("fireworks over them", 60 * 20),
    COOKIE("drops them a cookie", 4 * 60 * 20),
    POINT("shows them the nearest chest they can pay for", 90 * 20),
    KNOCK("knocks on the air beside them", 45 * 20);

    /** What a model is told. */
    final String says;
    /** Ticks before he may do it again. */
    final int rest;

    Gesture(String says, int rest) {
        this.says = says;
        this.rest = rest;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Gesture byId(@Nullable String id) {
        for (Gesture g : values()) if (g.id().equals(id)) return g;
        return NONE;
    }

    /** @return whether it made sense just now. If not, nothing has happened */
    boolean make(Run run, Watcher watcher, ServerPlayer player) {
        LiveSite site = run.siteOf(player);
        if (site == null || player.isSpectator()) return false;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        WalkingClaude claude = WalkingClaude.of(run);
        switch (this) {
            case NONE -> {
                return false;
            }
            case CHEER -> {
                Vec3 over = eye.add(0, 2.5, 0);
                burst(level, ParticleTypes.FIREWORK, over, 60, 0.18);
                burst(level, ParticleTypes.END_ROD, over, 16, 0.1);
                sound(level, over, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.8f, 1);
            }
            case COOKIE -> {
                if (site.fighting()) return false;
                ItemStack cookie = new ItemStack(Items.COOKIE);
                if (!player.getInventory().add(cookie)) return false;
                burst(level, ParticleTypes.HAPPY_VILLAGER, eye.add(player.getLookAngle()), 8, 0.05);
                sound(level, eye, SoundEvents.ITEM_PICKUP, 0.6f, 0.8f);
            }
            case POINT -> {
                Site.ChestSpot chest = site == run.hub() ? Moves.chestFor(watcher, player, 40, 0) : null;
                if (chest == null) return false;
                Vec3 to = site.site.world(Vec3.atCenterOf(chest.pos())), from = eye.add(0, -0.4, 0), step = to.subtract(from);
                int steps = (int) (step.length() * 2);
                for (int i = 2; i <= steps; i++) {
                    Vec3 at = from.add(step.scale(i / (double) steps));
                    level.sendParticles(player, ParticleTypes.WAX_ON, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
                burst(level, ParticleTypes.WAX_ON, to.add(0, 0.6, 0), 20, 0.3);
                sound(level, to, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.2f);
                if (claude != null) claude.lookAt(to);
            }
            case KNOCK -> {
                Vec3 at = eye.add(Vec3.directionFromRotation(0, player.getYRot() + 100).scale(1.5));
                burst(level, ParticleTypes.NOTE, at, 3, 1);
                sound(level, at, SoundEvents.WOODEN_DOOR_CLOSE, 0.5f, 1.6f);
            }
        }
        if (claude != null) claude.gesture(WalkingClaude.Gesture.valueOf(name()));
        return true;
    }

    private static void burst(ServerLevel level, ParticleOptions what, Vec3 at, int count, double speed) {
        level.sendParticles(what, at.x, at.y, at.z, count, 0.2, 0.2, 0.2, speed);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
