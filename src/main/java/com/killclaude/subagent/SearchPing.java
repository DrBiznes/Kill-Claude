package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Search's ability, which was the Site Map's job (james, 2026-12-30): it flies up and becomes a radar dish, an amber pulse sweeps out,
 * and the nearest chests its owner has not opened and shrines nobody has used show on the locator bar and the maps of the whole party, hidden
 * ones too ({@link com.killclaude.rooms.level.SiteLoot#find}), each with a pip and a short beam. It wins no fight.
 */
final class SearchPing implements Ability {
    static final int WAIT = 1200, FINDS = 3;
    /** From this much {@link Boost#SIZE} on, as pool 3 gives, it finds one more. Never two. */
    private static final int MORE_FROM = 15;
    /** How high above its owner it unfolds. */
    private static final double UP = 5;
    /** When the pulse goes, how long the ring takes to sweep out, how far it gets, and how far apart the finds answer. */
    private static final int PULSE = 10, SWEEP = 20, BETWEEN = 6, END = PULSE + SWEEP + 4;
    private static final double REACH = 30;
    private static final ParticleOptions AMBER = new DustParticleOptions(new Vector3f(1.0f, 0.75f, 0.15f), 1.8f);

    private int ticks, finds;
    private Vec3 middle = Vec3.ZERO;
    private List<Vec3> found = List.of();

    @Override
    public int waitTicks() {
        return WAIT;
    }

    static int finds(Sheet has) {
        return has.percent(Boost.SIZE) >= MORE_FROM ? FINDS + 1 : FINDS;
    }

    private static @Nullable LiveSite site(ServerPlayer owner) {
        Run run = RunManager.current();
        return run == null || !run.has(owner) ? null : run.siteOf(owner);
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        LiveSite site = site(owner);
        // At the ranch there is nothing to find but the dummy.
        if (!Ranch.at(owner) && (site == null || site.loot().unfound(owner) == 0)) return false;
        ticks = 0;
        finds = finds(has);
        found = List.of();
        pet.play("search");
        pet.chirp(1.4f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        pet.errand(owner.position().add(0, UP, 0));
        ticks++;
        if (ticks == PULSE) {
            middle = pet.position();
            LiveSite site = site(owner);
            var dummy = Ranch.at(owner) ? Ranch.dummy(owner) : null;
            found = dummy != null ? List.of(dummy.position()) : site == null ? List.of() : site.loot().find(owner, finds);
            KitFx.sound(pet, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 0.9f);
            if (!found.isEmpty() && dummy == null) owner.displayClientMessage(Component.translatable("killclaude.subagent.search.found", found.size()), true);
        }
        if (ticks > PULSE && ticks <= PULSE + SWEEP) ring(level, REACH * (ticks - PULSE) / SWEEP);
        for (int i = 0; i < found.size(); i++) {
            if (ticks != PULSE + BETWEEN * (i + 1)) continue;
            beam(level, found.get(i));
            KitFx.sound(pet, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.2f + 0.2f * i);
        }
        if (ticks < Math.max(END, PULSE + BETWEEN * found.size() + 4)) return true;
        pet.errand(null);
        return false;
    }

    private void ring(ServerLevel level, double radius) {
        int points = (int) Math.min(90, 12 + radius * 3);
        for (int i = 0; i < points; i++) {
            double turn = Math.PI * 2 * i / points;
            far(level, AMBER, middle.add(Math.cos(turn) * radius, -UP + 1, Math.sin(turn) * radius), 1);
        }
    }

    private static void beam(ServerLevel level, Vec3 at) {
        for (double y = 0; y < 5; y += 0.35) far(level, AMBER, at.add(0, y, 0), 1);
        far(level, ParticleTypes.END_ROD, at.add(0, 0.8, 0), 8);
    }

    /** Also seen from further than particles usually are. */
    private static void far(ServerLevel level, ParticleOptions particle, Vec3 at, int count) {
        for (ServerPlayer viewer : level.players()) level.sendParticles(viewer, particle, true, at.x, at.y, at.z, count, 0, 0, 0, 0);
    }

    @Override
    public void drop() {
        found = List.of();
    }
}
