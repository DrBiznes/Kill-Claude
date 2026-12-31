package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.backCamera;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Pictures of melee weapons at work, named {@code kc_fx_<id>_<what>.png}: a swing and the skill, from behind and from your own eyes, a
 * few enemies standing still. {@code KC_HELD} names the weapons, with commas; without it, every weapon with a chain.
 * {@code KC_PLAYGROUND_SELFTEST=1 KC_SELFTEST_ONLY=melee_fx KC_HELD=pointer,blade scripts/cloud-client.sh}
 */
final class MeleeFxScript {
    private MeleeFxScript() {}

    private static final Vec3 STAND = new Vec3(0.5, Playground.STAND_Y, -14.5);

    static void shots(Map<String, PlacedButton> buttons) {
        PlaygroundSelfTest.namedOnly = true;
        String only = System.getenv("KC_HELD");
        List<String> ids = new ArrayList<>();
        if (only != null && !only.isBlank()) ids.addAll(List.of(only.split(",")));
        else MeleeModule.ALL.forEach(item -> ids.add(item.getId().getPath()));
        // The first pictures of a client are slow to come: one to warm up on.
        then(20, player -> stage(player, ids.getFirst().trim(), false));
        then(1, player -> input(player, false, true));
        then(1, player -> input(player, false, false));
        then(40, player -> {});
        for (String id : ids) weapon(id.trim());
        then(20, player -> {
            clear(player);
            player.getInventory().clearContent();
            backCamera = false;
        });
    }

    private static void weapon(String id) {
        for (boolean eyes : new boolean[] {false, true}) {
            String view = eyes ? "eyes" : "behind";
            then(10, player -> stage(player, id, eyes));
            // Three hits of the chain, each caught as it shows.
            for (int i = 1; i <= 3; i++) {
                String name = id + "_" + view + "_swing" + i;
                then(1, player -> input(player, false, true));
                then(1, player -> input(player, false, false));
                then(eyes ? 3 : 4, player -> PlaygroundSelfTest.shot = name);
                then(3, player -> PlaygroundSelfTest.shot = name + "_late");
                then(14, player -> {});
            }
            // The katana's RMB is held, let go and then steered, so it has pictures of its own.
            if (id.equals("zero_latency")) {
                stopped(id, view, eyes);
                continue;
            }
            then(30, player -> stage(player, id, eyes));
            then(2, player -> {
                // Somebody for Force Quit to close: set late, a low health (the game caps the highest at 1024).
                if (id.equals("force_quit")) player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4), e -> e instanceof KcEnemy).forEach(e -> e.setHealth(200));
                input(player, true, true);
            });
            int[] at = id.equals("main_branch") ? new int[] {4, 6, 8, 12, 20, 30, 40, 50, 100, 106, 112, 118, 124} : new int[] {4, 6, 8, 12, 20, 30, 40, 50};
            // Brute Force has to be held to its fullest.
            int release = id.equals("brute_force") ? 34 : 20;
            if (id.equals("reply_all")) {
                then(1, MeleeFxScript::shootAtPlayer);
            }
            int last = id.equals("reply_all") ? 1 : 0;
            for (int tick : at) {
                String name = id + "_" + view + "_skill" + tick;
                then(tick - last, player -> PlaygroundSelfTest.shot = name);
                last = tick;
                if (tick == release || tick < release && release < tick + 10 && release != 20) {
                    then(release - tick + 1, player -> input(player, true, false));
                    last = release + 1;
                }
            }
            then(60, player -> input(player, true, false));
        }
    }

    /**
     * Zero Latency's RMB, by the tick from the press: in the sheath and its glint ({@code draw}), a perfect draw and the time it stops
     * ({@code open}), three dashes ({@code dash}), back into the sheath ({@code close}), the bang ({@code bang}) and the great sword
     * ({@code split}).
     */
    private static void stopped(String id, String view, boolean eyes) {
        String shot = id + "_" + view + "_";
        then(30, player -> stage(player, id, eyes));
        Timeline at = new Timeline();
        at.add(0, player -> input(player, true, true));
        for (int tick : new int[] {5, 13, 17}) at.shot(tick, shot + "draw" + tick);
        // Right after the glint: the long stop, and the last slash at its end.
        at.add(18, player -> input(player, true, false));
        for (int tick : new int[] {2, 6, 14}) at.shot(18 + tick, shot + "open" + tick);
        for (int i = 1; i <= 3; i++) {
            int from = 22 + 12 * i;
            at.add(from, player -> input(player, false, true));
            at.add(from + 1, player -> input(player, false, false));
            at.shot(from + 3, shot + "dash" + i);
            at.shot(from + 8, shot + "dash" + i + "_after");
        }
        // Turned back into the field, to see what hangs there.
        at.add(68, player -> look(player, STAND.add(0, 0.9, 3)));
        at.shot(71, shot + "held");
        at.add(72, player -> input(player, true, true));
        at.add(73, player -> input(player, true, false));
        at.shot(78, shot + "close6");
        // Level, as whoever fights would look: the great sword comes out of the sky that way.
        at.add(80, player -> look(player, player.getEyePosition().add(Vec3.directionFromRotation(0, player.getYRot()).scale(10))));
        for (int tick : new int[] {2, 5}) at.shot(83 + tick, shot + "bang" + tick);
        for (int tick : new int[] {8, 11, 13, 16, 20}) at.shot(83 + tick, shot + "split" + tick);
        at.run();
        then(60, player -> {});
    }

    /** Steps at named ticks, in the order they are added. */
    private static final class Timeline {
        private final List<Integer> ticks = new ArrayList<>();
        private final List<Consumer<ServerPlayer>> actions = new ArrayList<>();

        void add(int tick, Consumer<ServerPlayer> action) {
            ticks.add(tick);
            actions.add(action);
        }

        void shot(int tick, String name) {
            add(tick, player -> PlaygroundSelfTest.shot = name);
        }

        void run() {
            // A step's delay is how many ticks pass after it, besides the one it takes.
            for (int i = 0; i < ticks.size(); i++) then(i + 1 < ticks.size() ? Math.max(0, ticks.get(i + 1) - ticks.get(i) - 1) : 0, actions.get(i));
        }
    }

    private static void stage(ServerPlayer player, String id, boolean eyes) {
        clear(player);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("killclaude", id));
        player.setGameMode(GameType.ADVENTURE);
        player.setHealth(player.getMaxHealth());
        // Ping, Git Pull and Hard Fork want open floor between them and whom they are used on.
        double back = id.equals("ping") || id.equals("git_pull") || id.equals("hard_fork") ? 9 : 0;
        player.teleportTo(player.serverLevel(), STAND.x, STAND.y, STAND.z - back, 0f, 0f);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(item));
        player.getInventory().selected = 0;
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.getCooldowns().removeCooldown(item);
        look(player, STAND.add(0, 0.9, back > 0 ? -1.5 : 5));
        PlaygroundSelfTest.ourView = !eyes;
        backCamera = !eyes;
        double[][] stand = back > 0 ? new double[][] {{0, -1.5}, {-2.5, 9}, {2.5, 10}} : new double[][] {{-1.1, 2.6}, {1.1, 2.8}, {0, 5}, {-2.5, 9}, {2.5, 10}};
        for (double[] at : stand) {
            Mob enemy = EnemyEntities.TOKEN.get().create(player.serverLevel());
            enemy.moveTo(STAND.x + at[0], STAND.y, STAND.z + at[1], 180, 0);
            enemy.setNoAi(true);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000);
            enemy.setHealth(5000);
            player.serverLevel().addFreshEntity(enemy);
        }
    }

    /** Shots that stand about the player, for Reply All to keep and send back. */
    private static void shootAtPlayer(ServerPlayer player) {
        LivingEntity sender = player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20), e -> e instanceof KcEnemy).stream().findFirst().orElse(null);
        for (int i = 0; i < 8; i++) {
            Vec3 at = player.position().add(Math.cos(i * 0.785) * 3, 1.5, Math.sin(i * 0.785) * 3);
            com.killclaude.enemy.EnemyProjectiles.spawn(player.serverLevel(), sender, at, new Vec3(0, 0, -1), 0, com.killclaude.combat.ProjectileColor.ORANGE, 0, com.killclaude.KcIds.id("test"), 100);
        }
    }

    private static void clear(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), e -> e instanceof KcEnemy).forEach(LivingEntity::discard);
    }

    private static void input(ServerPlayer player, boolean secondary, boolean down) {
        if (player.getMainHandItem().is(KitRegistry.BLADE.get())) {
            KcNetwork.onActionInput.accept(new ActionInputPayload(secondary ? ActionSlot.SECONDARY : ActionSlot.PRIMARY, down), player);
            return;
        }
        ActionServer.onInput(new ArsenalInputPayload(secondary, down), player);
    }
}
