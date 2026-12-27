package com.killclaude.rooms.sets;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Trying layouts from the playground: a run whose only aim is this branch. Server thread only. Testers' text, so plain and in English. */
public final class SetPlay {
    private SetPlay() {}

    private enum Step { LEAVING, BUILDING }

    /** What was asked for and hasn't happened yet: out of the old run, then into the new one. */
    private static @Nullable Asked asked;

    private static final class Asked {
        final RoomSet set;
        final Layout.Plan plan;
        final boolean toBoss;
        Step step = Step.LEAVING;

        Asked(RoomSet set, Layout.Plan plan, boolean toBoss) {
            this.set = set;
            this.plan = plan;
            this.toBoss = toBoss;
        }
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> asked = null);
    }

    /** Everyone goes to the door of this layout, or to the room before its boss. A run that is on is left first. */
    static void play(MinecraftServer server, RoomSet set, Layout.Plan plan, boolean toBoss) {
        if (asked != null) return;
        Layouts.prepare(set, plan);
        asked = new Asked(set, plan, toBoss);
        if (RunManager.busy()) RunManager.quit();
        server.getPlayerList().broadcastSystemMessage(Component.literal("Layout " + plan.seed() + ": " + String.join(", ", plan.names()).replace('_', ' ')), false);
    }

    static void fresh(MinecraftServer server, RoomSet set) {
        play(server, set, Layouts.fresh(set, new Random()), false);
    }

    private static void tick(MinecraftServer server) {
        if (asked == null) return;
        if (asked.step == Step.LEAVING) {
            if (RunManager.busy()) return;
            List<ServerPlayer> players = server.getPlayerList().getPlayers().stream().filter(p -> p.isAlive() && !p.isSpectator()).toList();
            Component problem = RunManager.start(server, players, "terraces", asked.plan.seed(), null, asked.set.id());
            asked.step = Step.BUILDING;
            if (problem == null) return;
            server.getPlayerList().broadcastSystemMessage(problem, false);
            asked = null;
            return;
        }
        Run run = RunManager.current();
        if (run != null) {
            // It started before the boss, as every run that asks for one branch does.
            if (!asked.toBoss) {
                String slot = run.dealt().entrySet().stream().filter(e -> e.getValue().equals(asked.set.id())).findFirst().orElseThrow().getKey();
                run.travel(run.hub(), "wing:" + slot, run.party());
            }
            asked = null;
        } else if (!RunManager.busy()) {
            asked = null;
        }
    }

    /** In the playground a layout has two signs to click at its start and at its end. */
    static void signs(LiveSite live, Layout layout) {
        if (!Playground.owns(live.level.getServer())) return;
        for (Layout.Post post : layout.posts) {
            sign(live, post.left(), post.faces(), "New layout", player -> fresh(player.server, layout.set));
            sign(live, post.right(), post.faces(), "Playground", player -> RunManager.quit());
        }
    }

    private static void sign(LiveSite live, BlockPos at, Direction faces, String label, Consumer<ServerPlayer> action) {
        live.set(at, Blocks.BAMBOO_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(faces)));
        if (live.level.getBlockEntity(live.site.world(at)) instanceof SignBlockEntity sign) {
            sign.setText(new SignText().setMessage(1, Component.literal(label)).setMessage(2, Component.literal("(click me)")), true);
            sign.setWaxed(true);
        }
        live.onClick(at, action);
    }
}
