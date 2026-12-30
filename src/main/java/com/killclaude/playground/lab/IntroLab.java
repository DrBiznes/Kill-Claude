package com.killclaude.playground.lab;

import com.killclaude.camera.Films;
import com.killclaude.sound.Conductor;
import com.killclaude.camera.Intro;
import com.killclaude.enemy.boss.BossEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** A boss comes in before whoever pressed, with its film, and is gone again: no fight and no way to it (docs/CAMERA.md §6). */
public final class IntroLab {
    private IntroLab() {}

    /** How long it stays after its film, in ticks. */
    private static final int STAYS = 160;

    private record Shown(BossEntity boss, int until) {}

    private static final List<Shown> SHOWN = new ArrayList<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerTickEvent.Post event) -> SHOWN.removeIf(shown -> {
            if (!shown.boss.isRemoved() && shown.boss.tickCount < shown.until) return false;
            shown.boss.discard();
            Conductor.demoOver();
            return true;
        }));
        gameBus.addListener((ServerStoppedEvent event) -> SHOWN.clear());
    }

    public static void show(ServerPlayer player, ResourceLocation id) {
        if (!(BuiltInRegistries.ENTITY_TYPE.get(id).create(player.serverLevel()) instanceof BossEntity boss)) return;
        SHOWN.forEach(shown -> shown.boss.discard());
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 at = player.position().add(look.scale(9 + boss.getBbWidth()));
        boss.moveTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        boss.onShow();
        player.serverLevel().addFreshEntity(boss);
        Films.bossEnters(boss, List.of(player));
        // Its song too, so that the two can be heard together (docs/SOUND.md §3c).
        Conductor.demoFight(id, boss.getType().getDescription().getString());
        SHOWN.add(new Shown(boss, Intro.of(boss).ticks() + STAYS));
    }
}
