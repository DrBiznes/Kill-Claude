package com.killclaude.rooms.content.cold_storage.hidden.snow_globe;

import com.killclaude.camera.Films;
import com.killclaude.enemy.boss.SkaterEntity;
import com.killclaude.rooms.level.LiveSite;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The globe's shake key, and the words over it that say what a turn will do now (docs/layers/cold_storage/README.md §4e).
 *
 * <ul>
 *   <li>Without The Skater it rumbles for 1.5 s, shakes, and winds back for 20 s, counted down over it.</li>
 *   <li>With her it acts at once, and there is one turn for each jump: in the air it brings her down, too early it jams until she
 *       crouches again.</li>
 * </ul>
 */
final class ShakeKey {
    private static final int COOLDOWN_TICKS = 400; // 20 s
    private static final int RUMBLE_TICKS = 30;    // 1.5 s
    /** A turn held from just before take-off lands this long after it, so she is seen to leave the ice. */
    private static final int HELD_TICKS = 6;
    private static final String LABEL = "globe_key";

    private final LiveSite live;
    private final int cx, floorFeet, cz;
    private int plan;
    private long readyAt;
    private boolean shaking;
    private @Nullable SkaterEntity boss;
    private boolean jammed, held;

    ShakeKey(LiveSite live, int cx, int floorFeet, int cz) {
        this.live = live;
        this.cx = cx;
        this.floorFeet = floorFeet;
        this.cz = cz;
    }

    /** She has come in: from here the key answers to her jumps. */
    void boss(SkaterEntity skater) {
        boss = skater;
        jammed = false;
        held = false;
        label("wait", ChatFormatting.GRAY);
    }

    private boolean dancing() {
        return boss != null && boss.isAlive() && !boss.isFreed();
    }

    void turn(ServerPlayer player) {
        if (dancing()) turnAtHer(player);
        else turnGlobe(player);
    }

    // ---- With The Skater ------------------------------------------------------------------------

    private void turnAtHer(ServerPlayer player) {
        if (boss.cue() == SkaterEntity.Cue.DOWN) {
            tell(player, "down", ChatFormatting.GREEN);
        } else if (jammed) {
            clunk();
            tell(player, "jammed", ChatFormatting.RED);
        } else if (boss.cue() == SkaterEntity.Cue.UP) {
            catchHer();
        } else if (boss.aboutToJump()) {
            held = true;
            sound(SoundEvents.LEVER_CLICK, 2, 1.6f);
        } else {
            jammed = true;
            held = false;
            clunk();
            label("jammed", ChatFormatting.RED);
            tell(player, "early", ChatFormatting.RED);
        }
    }

    void cue(SkaterEntity.Cue cue) {
        switch (cue) {
            case WINDING -> {
                jammed = false;
                held = false;
                label("ready", ChatFormatting.YELLOW);
            }
            case FIB -> {
                if (!jammed) label("fib", ChatFormatting.GOLD);
            }
            case UP -> {
                if (jammed) return;
                label("now", ChatFormatting.GREEN);
                for (ServerPlayer player : live.playersHere()) tell(player, "now", ChatFormatting.GREEN);
                sound(SoundEvents.BELL_BLOCK, 3, 1.4f);
                Vec3 key = over(1);
                live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, key.x, key.y, key.z, 30, 0.8, 0.8, 0.8, 0);
                if (held) live.after(HELD_TICKS, () -> {
                    if (held && dancing() && boss.cue() == SkaterEntity.Cue.UP) catchHer();
                });
            }
            case WAITING -> {
                held = false;
                if (!jammed) label("wait", ChatFormatting.GRAY);
            }
            case DOWN -> {
                jammed = false;
                held = false;
                label("down", ChatFormatting.GREEN);
            }
            case GONE -> live.hide(LABEL);
        }
    }

    private void catchHer() {
        held = false;
        if (!boss.onGlobeShaken()) return;
        shake(1);
        for (ServerPlayer player : live.playersHere()) tell(player, "caught", ChatFormatting.GREEN);
    }

    // ---- Without her ----------------------------------------------------------------------------

    private void turnGlobe(ServerPlayer player) {
        long now = live.level.getGameTime();
        if (shaking) return;
        if (now < readyAt) {
            clunk();
            player.displayClientMessage(Component.translatable("killclaude.snow_globe.key.winding", secondsLeft()).withStyle(ChatFormatting.RED), true);
            return;
        }
        shaking = true;
        readyAt = now + COOLDOWN_TICKS;
        label("shaking", ChatFormatting.YELLOW);
        sound(SoundEvents.RAVAGER_ROAR, 1.4f, 0.55f);
        for (ServerPlayer here : live.playersHere()) Films.shake(here, 0.45f);
        Vec3 mid = over(0);
        live.level.sendParticles(ParticleTypes.SNOWFLAKE, mid.x, mid.y, mid.z, 90, 14.0, 2.0, 14.0, 0.08);
        live.after(RUMBLE_TICKS, () -> {
            shaking = false;
            shake(0.8f);
            // The same shake that stirs the snow brings the weather down, once the house has been looked into.
            if (live.isCleared("globe_garden") && live.facts().has(SnowGlobe.ID, "house")) live.start("globe_whiteout");
            countDown();
        });
    }

    private long secondsLeft() {
        return Math.max(0, (readyAt - live.level.getGameTime() + 19) / 20);
    }

    private void countDown() {
        // Her words stand there now.
        if (dancing()) return;
        if (live.level.getGameTime() >= readyAt) {
            label("charged", ChatFormatting.GREEN);
            sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 1.4f);
            return;
        }
        label(Component.translatable("killclaude.snow_globe.key.winding", secondsLeft()), ChatFormatting.GRAY);
        live.after(20, this::countDown);
    }

    // ---- Both -----------------------------------------------------------------------------------

    private void shake(float camera) {
        plan = plan % 3 + 1;
        SnowGlobe.shaken(live, plan, cx, floorFeet, cz);
        for (ServerPlayer player : live.playersHere()) Films.shake(player, camera);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 1.1f, 0.7f);
        Vec3 mid = over(4);
        live.level.sendParticles(ParticleTypes.SNOWFLAKE, mid.x, mid.y, mid.z, 140, 15.0, 4.0, 15.0, 0.12);
    }

    /** So far above the floor at the middle of the globe, in the world. */
    private Vec3 over(double up) {
        return live.site.world(new Vec3(cx + 0.5, floorFeet + up, cz + 0.5));
    }

    private void clunk() {
        sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 2, 0.6f);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        Vec3 key = live.site.world(new Vec3(cx + 0.5, floorFeet + 1, cz - 5.5));
        live.level.playSound(null, key.x, key.y, key.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private static void tell(ServerPlayer player, String what, ChatFormatting colour) {
        player.displayClientMessage(Component.translatable("killclaude.snow_globe.key." + what).withStyle(colour), true);
    }

    private void label(String what, ChatFormatting colour) {
        label(Component.translatable("killclaude.snow_globe.key." + what), colour);
    }

    private void label(Component text, ChatFormatting colour) {
        live.hide(LABEL);
        live.label(LABEL, text, colour.getColor(), new Vec3(cx + 0.5, floorFeet + 3.2, cz - 5.5));
    }
}
