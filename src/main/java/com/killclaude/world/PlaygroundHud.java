package com.killclaude.world;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.net.BuildsPayload;
import com.killclaude.net.HudPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.ProcPayload;
import com.killclaude.run.HudFeed;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** {@code /killclaude playground hud ...}: every part of the HUD with made-up numbers, for looking at it alone. */
final class PlaygroundHud {
    private PlaygroundHud() {}

    private static final int BOSS_TICKS = 24 * 20, WAVE_TICKS = 30, WAVE_SIZE = 9, WAVES = 3;
    /** One button press on the difficulty: a good part of a mood, so that the filling shows as well. */
    private static final double STEP = 0.17, MAX = 2.5;
    private static final UUID[] FRIENDS = {new UUID(7, 1), new UUID(7, 2), new UUID(7, 3)};

    private static @Nullable ServerBossEvent boss, wave;
    private static int bossAge, waveAge, partyAge;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> clear());
    }

    static LiteralArgumentBuilder<CommandSourceStack> branch() {
        return Commands.literal("hud")
                .then(button("party", player -> party(false)))
                .then(button("down", player -> party(true)))
                .then(button("boss", player -> {
                    drop(boss);
                    boss = bar(player, Component.translatable("entity.killclaude.tutorial"), BossEvent.BossBarOverlay.NOTCHED_6);
                    bossAge = 0;
                }))
                .then(button("wave", player -> {
                    drop(wave);
                    wave = bar(player, Component.translatable("killclaude.run.wave", 1, WAVES), BossEvent.BossBarOverlay.PROGRESS);
                    waveAge = 0;
                }))
                .then(button("difficulty", player -> {
                    HudFeed.extraClock = true;
                    HudFeed.extraDifficulty = HudFeed.extraDifficulty == 0 ? 1.05 : HudFeed.extraDifficulty >= MAX ? 1.05 : Math.min(MAX, HudFeed.extraDifficulty + STEP);
                }))
                .then(button("clock", player -> {
                    if (HudFeed.extraDifficulty == 0) HudFeed.extraDifficulty = 1.05;
                    HudFeed.extraClock = !HudFeed.extraClock;
                }))
                .then(button("procs", player -> {
                    for (Passive passive : List.of(Passive.AUTOCOMPLETE, Passive.GRADIENT_DESCENT, Passive.ZERO_SHOT)) proc(player, passive);
                    proc(player, Passive.AUTOCOMPLETE);
                }))
                .then(button("clear", player -> clear()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> button(String id, Consumer<ServerPlayer> action) {
        return Commands.literal(id).executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            if (!Playground.isPlayground(player.level())) return 0;
            action.accept(player);
            return 1;
        });
    }

    private static void proc(ServerPlayer player, Passive passive) {
        KcNetwork.sendToPlayer(player, new ProcPayload(passive.ordinal()));
    }

    private static ServerBossEvent bar(ServerPlayer player, Component name, BossEvent.BossBarOverlay overlay) {
        ServerBossEvent bar = new ServerBossEvent(name, BossEvent.BossBarColor.WHITE, overlay);
        bar.addPlayer(player);
        return bar;
    }

    private static void drop(@Nullable ServerBossEvent bar) {
        if (bar != null) bar.removeAllPlayers();
    }

    private static void party(boolean down) {
        HudFeed.EXTRA_PARTY.clear();
        HudFeed.EXTRA_BUILDS.clear();
        partyAge = 0;
        members(down);
        HudFeed.EXTRA_BUILDS.add(build(0, 57, List.of(KitRegistry.BLADE.get()), Passive.LOW_LATENCY, 3, Passive.AUTOCOMPLETE, 2, Passive.LAZY_LOADING, 2,
                Passive.ZERO_SHOT, 1, Passive.CHECKSUM_RING, 1, Passive.AIR_GAP, 2));
        HudFeed.EXTRA_BUILDS.add(build(1, 12, List.of(ItemModule.HOOKSHOT.get()), Passive.STACK_TRACE, 4, Passive.HEADROOM, 2, Passive.WARM_CACHE, 1,
                Passive.GRADIENT_DESCENT, 1));
        HudFeed.EXTRA_BUILDS.add(build(2, 31, List.of(), Passive.HEARTBEAT_PENDANT, 1, Passive.FINE_TUNE, 2));
    }

    private static boolean thirdDown;

    private static void members(boolean down) {
        thirdDown = down;
        // The second one's health goes up and down, to see the bar turn red.
        float health = 11 + 9 * (float) Math.sin(partyAge / 30.0);
        HudFeed.EXTRA_PARTY.clear();
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[0], "mira", 16, 20, false));
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[1], "tobes", Math.max(1, Math.round(health)), 24, false));
        HudFeed.EXTRA_PARTY.add(new HudPayload.Member(FRIENDS[2], "junowithalongname", down ? 0 : 20, 20, down));
    }

    /** @param passives each followed by how many */
    private static BuildsPayload.Build build(int friend, int tokens, List<Item> gear, Object... passives) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < passives.length; i += 2) stacks.add(new ItemStack(ItemModule.item((Passive) passives[i]), (Integer) passives[i + 1]));
        return new BuildsPayload.Build(FRIENDS[friend], tokens, gear.stream().map(ItemStack::new).toList(), stacks);
    }

    private static void clear() {
        drop(boss);
        drop(wave);
        boss = wave = null;
        HudFeed.clearExtras();
    }

    private static void tick(ServerTickEvent.Post event) {
        if (!HudFeed.EXTRA_PARTY.isEmpty() && ++partyAge % 5 == 0) members(thirdDown);
        if (boss != null) {
            float left = 1 - ++bossAge / (float) BOSS_TICKS;
            if (left < 0) {
                drop(boss);
                boss = null;
            } else {
                boss.setProgress(left);
                HudFeed.fight(event.getServer(), new HudPayload.Fight(boss.getId(), true, 1, 3, 0, 0));
            }
        }
        if (wave != null) {
            int step = ++waveAge / WAVE_TICKS, round = step / WAVE_SIZE + 1;
            if (round > WAVES) {
                drop(wave);
                wave = null;
            } else {
                wave.setName(Component.translatable("killclaude.run.wave", round, WAVES));
                HudFeed.fight(event.getServer(), new HudPayload.Fight(wave.getId(), false, round, WAVES, WAVE_SIZE - step % WAVE_SIZE, WAVE_SIZE));
            }
        }
    }
}
