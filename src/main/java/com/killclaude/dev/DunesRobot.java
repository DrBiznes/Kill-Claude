package com.killclaude.dev;

import static com.killclaude.dev.RunSelfTest.act;
import static com.killclaude.dev.RunSelfTest.check;
import static com.killclaude.dev.RunSelfTest.log;
import static com.killclaude.dev.RunSelfTest.me;
import static com.killclaude.dev.RunSelfTest.on;
import static com.killclaude.dev.RunSelfTest.until;
import static com.killclaude.dev.RunSelfTest.waitTicks;

import com.killclaude.KcIds;
import com.killclaude.items.Tokens;
import com.killclaude.physics.yacht.Sailing;
import com.killclaude.physics.yacht.Yacht;
import com.killclaude.rooms.content.sandbox.Dunes;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The sand yacht in a real run of The Sandbox, for {@link RunSelfTest}: a lap under full sail, all three crates, and nothing left behind. */
final class DunesRobot {
    private DunesRobot() {}

    static void yacht() {
        act(() -> RunSelfTest.server.tickRateManager().setTickRate(20));
        Component refused = on(() -> RunManager.start(RunSelfTest.server, List.of(me()), "sandbox", RunSelfTest.SEED, StartingSet.BLADE, "place/yacht"));
        if (refused != null) throw new RunSelfTest.Failed("start refused: " + refused.getString());
        until("the levels", 4000, () -> RunManager.current() != null && me().level().dimension() == KcIds.RUN);
        Run run = RunManager.current();
        LiveSite hub = run.hub();
        until("the yacht", 600, () -> Dunes.yacht(hub) != null);
        waitTicks(100);
        List<String> way = on(() -> Dunes.RUT.moved(Vec3.atLowerCornerOf(hub.site.origin)).inTheWay(hub.level));
        // The crates' own flags and lids stand in the sand beside the way, not in it.
        check(way.isEmpty(), "in the yacht's way: " + way);
        RunSelfTest.quick("yacht_home");
        Yacht yacht = on(() -> Dunes.yacht(hub));
        act(() -> {
            Vec3 stern = yacht.stern(hub.level);
            Vec3 winch = com.killclaude.physics.SableBridge.toWorld(hub.level, yacht.winch().getCenter());
            Vec3 at = winch.add(stern.subtract(winch).normalize().scale(1.4));
            me().teleportTo(hub.level, at.x, at.y + 0.6, at.z, me().getYRot(), 5);
        });
        waitTicks(30);
        check(on(() -> yacht.crew(hub.level).contains(me())), "not on the yacht at the start: " + on(() -> yacht.onDeck(hub.level, me().position())));
        int before = on(() -> Tokens.balance(me()));
        for (int i = 0; i < Sailing.FULL; i++) {
            act(() -> winch(hub, yacht));
            waitTicks(8);
        }
        double fastest = 0;
        int off = 0;
        for (int i = 0; i < 80 && on(() -> yacht.towed().size()) < 3; i++) {
            waitTicks(10);
            fastest = Math.max(fastest, on(() -> yacht.sailing().speed()));
            if (!on(() -> yacht.crew(hub.level).contains(me()))) off++;
            act(() -> face(yacht.towedAt(hub.level).isEmpty() ? null : yacht.towedAt(hub.level).getFirst()));
            if (i % 12 == 8) RunSelfTest.quick("yacht_ride_" + i);
        }
        List<String> towed = on(yacht::towed);
        log("  a lap: at most {} blocks a second, off the deck in {} looks, on the rope {}", fastest, off, towed);
        check(off == 0, "thrown off the yacht in " + off + " looks");
        check(towed.size() == 3, "only these crates on the rope: " + towed);
        waitTicks(20);
        RunSelfTest.quick("yacht_three");
        act(() -> winch(hub, yacht));
        until("the crates to break open", 900, () -> yacht.towed().isEmpty());
        waitTicks(20);
        RunSelfTest.quick("yacht_open");
        int paid = on(() -> Tokens.balance(me())) - before;
        log("  the crates paid {} Tokens, health {}", paid, on(() -> me().getHealth()));
        check(paid > 0, "the crates paid nothing");
        check(on(() -> !hub.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(me().blockPosition()).inflate(60)).isEmpty() || !me().getInventory().isEmpty()), "no loot from the deep crate");
        act(RunManager::quit);
        waitTicks(60);
        check(on(() -> com.killclaude.physics.PhysicsRegistry.bodies(RunSelfTest.server.getLevel(KcIds.RUN), "site/sandbox/yacht").isEmpty()), "the yacht is left behind after the run");
    }

    private static void winch(LiveSite hub, Yacht yacht) {
        BlockPos pos = yacht.winch();
        me().gameMode.useItemOn(me(), hub.level, me().getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    /** Turns the head only: a teleport on a moving deck would set the rider back. */
    private static void face(Vec3 at) {
        ServerPlayer player = me();
        if (at != null) player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }
}
