package com.killclaude.talk;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.follower.FollowerEntity;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.opening.Opening;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import com.killclaude.world.locals.LocalEntity;
import com.killclaude.world.locals.Locals;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Two or three of our people who talk with each other in front of whoever pressed, in the boxes of {@code client/SpeechBubble}. The lines are the game's own. */
@PlaygroundStation
public final class TalkStation extends BasicStation {
    /** How long they stand there after the last line. */
    private static final int STAYS = 20 * 5;
    private static final String KEEPER = "killclaude.follower.keeper.";

    private record Turn(Mob who, Component line) {}

    private static final List<Mob> CAST = new ArrayList<>();
    private static final List<Turn> TURNS = new ArrayList<>();
    private static int next, wait;
    /** All of them speak without waiting for each other. */
    private static boolean atOnce;

    public TalkStation() {
        super("talk", "PEOPLE TALKING", District.HUB, 19, Blocks.WHITE_TERRACOTTA);
    }

    public static void init(IEventBus gameBus) {
        gameBus.addListener((ServerTickEvent.Post event) -> tick());
        gameBus.addListener((ServerStoppingEvent event) -> clear());
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("keeper", "Claude and a Keeper", "three lines, in turn", player -> {
                    clear();
                    Mob claude = claude(player, -1.3), keeper = keeper(player, 1.3);
                    turn(claude, KEEPER + "meets.cold_storage.1");
                    turn(keeper, KEEPER + "answers.cold_storage.1");
                    turn(claude, KEEPER + "goes.cold_storage.1");
                }),
                StationButton.action("local", "Claude and Porch", "the first arrival", player -> {
                    clear();
                    Mob claude = claude(player, -1.1), local = local(player, 1.1);
                    for (Opening.Line line : Opening.talk("terraces")) turn(line.claude() ? claude : local, line.key());
                }),
                StationButton.action("crowd", "Three at once", "nobody waits", player -> {
                    clear();
                    atOnce = true;
                    Mob claude = claude(player, 0), keeper = keeper(player, 1.5), local = local(player, -1.5);
                    turn(local, "killclaude.local.terraces.greeter.worried.1");
                    turn(keeper, KEEPER + "answers.terraces.3");
                    turn(claude, KEEPER + "goes.terraces.2");
                }),
                StationButton.action("stop", "Send them away", "", player -> clear()));
    }

    private static void turn(@Nullable Mob who, String key) {
        if (who != null) TURNS.add(new Turn(who, Component.translatable(key)));
    }

    private static void clear() {
        CAST.forEach(Mob::discard);
        CAST.clear();
        TURNS.clear();
        next = 0;
        wait = 20;
        atOnce = false;
    }

    private static void tick() {
        if (CAST.isEmpty() || wait-- > 0) return;
        if (next >= TURNS.size() || CAST.stream().anyMatch(Mob::isRemoved)) {
            clear();
            return;
        }
        Turn now = TURNS.get(next++);
        int takes = Talk.say((Speaker) now.who(), now.line());
        wait = atOnce ? 10 : takes;
        if (next == TURNS.size()) wait = takes + STAYS;
        // They look at whoever speaks, and that one at the nearest of them.
        for (Mob mob : CAST) look(mob, mob != now.who() ? now.who() : CAST.stream().filter(m -> m != mob).min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(mob))).orElse(mob), wait);
    }

    private static void look(Mob who, Mob at, int ticks) {
        if (who instanceof FollowerEntity claude) claude.face(at.getEyePosition(), ticks);
        if (who instanceof LocalEntity local) local.attend(at.position());
        if (who instanceof KeeperEntity keeper) keeper.getLookControl().setLookAt(at);
    }

    // ---- Who is there ---------------------------------------------------------------------------

    private static @Nullable Mob claude(ServerPlayer player, double right) {
        FollowerEntity claude = WalkingClaude.FOLLOWER.get().create(player.serverLevel());
        if (claude != null) claude.setCustomName(Component.translatable("killclaude.hub.name.host"));
        return put(player, claude, right);
    }

    private static @Nullable Mob keeper(ServerPlayer player, double right) {
        return put(player, EnemyEntities.KEEPER.get().create(player.serverLevel()), right);
    }

    private static @Nullable Mob local(ServerPlayer player, double right) {
        LocalEntity local = Locals.LOCAL.get().create(player.serverLevel());
        if (local == null) return null;
        Vec3 at = spot(player, right);
        local.settle(Folk.values()[0], "terraces.greeter", 1, Act.IDLE, at, player.getYRot() + 180, null, false);
        // So that nothing it does by itself comes in between.
        local.call(at);
        return put(player, local, right);
    }

    private static @Nullable Mob put(ServerPlayer player, @Nullable Mob mob, double right) {
        if (mob == null) return null;
        Vec3 at = spot(player, right);
        float yaw = player.getYRot() + 180;
        mob.moveTo(at.x, at.y, at.z, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        ServerLevel level = player.serverLevel();
        PlaygroundEntities.add(level, mob);
        CAST.add(mob);
        return mob;
    }

    /** In front of the player, to one side. */
    private static Vec3 spot(ServerPlayer player, double right) {
        double yaw = Math.toRadians(player.getYRot());
        return player.position().add(-Math.sin(yaw) * 4 - Math.cos(yaw) * right, 0, Math.cos(yaw) * 4 - Math.sin(yaw) * right);
    }
}
