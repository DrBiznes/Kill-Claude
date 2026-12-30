package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/**
 * The Search's ability, which was the Site Map's job (james, 2026-12-30): it flies up, turns once, and the nearest chests its owner has not
 * opened and shrines nobody has used show on the locator bar and the maps of the whole party, hidden ones too
 * ({@link com.killclaude.rooms.level.SiteLoot#find}). It wins no fight.
 */
final class SearchPing implements Ability {
    private int ticks;

    @Override
    public int waitTicks() {
        return SubagentTuning.SEARCH_WAIT;
    }

    private static @Nullable LiveSite site(ServerPlayer owner) {
        Run run = RunManager.current();
        return run == null || !run.has(owner) ? null : run.siteOf(owner);
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        LiveSite site = site(owner);
        if (site == null || site.loot().unfound(owner) == 0) return false;
        ticks = SubagentTuning.SEARCH_TICKS;
        pet.play("spin");
        pet.chirp(1.4f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        pet.errand(owner.position().add(0, SubagentTuning.SEARCH_UP, 0));
        if (ticks % 4 == 0) KitFx.particles(owner.serverLevel(), ParticleTypes.END_ROD, pet.position().add(0, 0.5, 0), 2, 0.2, 0.02);
        if (--ticks > 0) return true;
        pet.errand(null);
        LiveSite site = site(owner);
        int found = site == null ? 0 : site.loot().find(owner, SubagentTuning.SEARCH_FINDS);
        KitFx.sound(pet, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 1.3f);
        if (found > 0) owner.displayClientMessage(Component.translatable("killclaude.subagent.search.found", found), true);
        return false;
    }
}
