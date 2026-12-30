package com.killclaude.rooms.content.frontier.built.derby;

import com.killclaude.rooms.content.frontier.Boards;
import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import com.killclaude.rooms.content.frontier.GameRecords;
import com.killclaude.rooms.content.frontier.RanchCarrotItem;
import com.killclaude.rooms.content.frontier.TinEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Derby (README §5b): a horse race you have to win, in three heats, against Odds-On, who cheats where you can see it coming.
 * Everybody rides at once on horses that are all alike. A heat is passed when any one rider is home before him; a heat lost is
 * run again, and he is a little slower each time.
 *
 * <p>Until his model comes he is a suit of tin on a dark horse.
 */
public final class Derby {
    private Derby() {}

    // ---- Numbers, all first guesses (README §10) -------------------------------------------------

    /** Blocks a second: a little faster than a gallop without carrots (about 11.9), no faster than that on a bend, and his rocket. */
    public static final double PACE = 12.8, SLOW = 11.8, ROCKET = 16;
    /** At a fence of the steeplechase he is this slow, from this far before it to as far behind: about a third of a second lost at each. */
    static final double HOP = 7, HOP_NEAR = 2.5;
    /** His rocket burns this long on a stretch that allows it, then rests. He shows a white flash this long before. */
    public static final int BURN = 36, REST = 70, WARN = 20;
    /** Each lost heat makes him this much slower, down to the second: eight lost heats, so that nobody is stuck at a wool for good (the README said 12%). */
    static final double EASIER = 0.03, EASIEST = 0.24;
    static final int COUNT = 80, AFTER = 100, TOO_LONG = 20 * 240;
    /** A bale every so often, shown a second before it lies there. */
    static final int BALE_EVERY = 50, BALE_WARN = 20;
    private static final int F = Frontier.FLOOR;

    public enum Phase { IDLE, COUNT, RUN, DUEL, OVER }

    private static final class Rider {
        final UUID id;
        final String name;
        double along;
        /** Ticks into the heat when they crossed the line, or -1. */
        int home = -1;
        final Set<BlockPos> bales = new HashSet<>();
        int slowed;

        Rider(ServerPlayer player) {
            id = player.getUUID();
            name = player.getGameProfile().getName();
        }
    }

    private static Phase phase = Phase.IDLE;
    private static int heat, clock;
    private static Course course;
    private static final Map<UUID, Rider> RIDERS = new LinkedHashMap<>();
    /** His clockwork horse, and Odds-On on its saddle. Both are tin: where they are is worked out here. */
    private static TinEntity rival, jockey;
    /** Where the top of the saddle is, above the horse's feet. */
    private static final double SADDLE = 1.44;
    private static double rivalAlong, rivalSlower;
    private static int rivalHome, burn, rest, sinceBale;
    private static boolean gateShut, lastWon;
    /** Odds-On has come in with his film once this run. */
    private static boolean met;
    /** How long this heat's count is: longer by his film when it plays, so that the numbers come after his name. */
    private static int counts = COUNT;
    public static final int FILM = 110;
    /** Blocks a heat put into the world, and what was there. */
    private static final Map<BlockPos, BlockState> PUT = new HashMap<>();
    private static final Map<BlockPos, Integer> BALES_COMING = new HashMap<>();
    private static final Set<BlockPos> BALES = new HashSet<>();

    /** What the run remembers: the next heat to win, how often each was lost, who won what, and the best time for each heat. */
    private static int open = 1;
    private static boolean champion;
    private static final int[] LOST = new int[4];
    private static final Map<String, Integer> WINS = new HashMap<>();
    private static final Map<Integer, Map<String, Integer>> BEST = new HashMap<>();
    /** How well each won heat went, 1 to 1.5, and whose purse is still to be paid. */
    private static final double[] QUALITY = new double[4];
    public static final List<UUID> PURSES = new ArrayList<>();

    /** 0 for a branch won at the bare mark, 1 for one won half as well again or better: the three heats together. */
    public static double quality() {
        return Math.max(0, Math.min(1, ((QUALITY[1] + QUALITY[2] + QUALITY[3]) / 3 - 1) / 0.5));
    }

    public static Phase phase() {
        return phase;
    }

    /** Whether heat 3 has been won: the branch is done. */
    public static boolean champion() {
        return champion;
    }

    /** What a run that was saved and loaded had won already. */
    public static void restore(int heat, boolean won) {
        open = Math.max(1, Math.min(3, heat));
        champion = won;
    }

    public static void wonForTest(ServerLevel level) {
        if (phase != Phase.IDLE) end(level, false);
        restore(3, true);
    }

    public static int openHeat() {
        return open;
    }

    static boolean holdsCarrots(ServerPlayer player) {
        return phase == Phase.COUNT && RIDERS.containsKey(player.getUUID());
    }

    public static void forget() {
        Hoops.clear();
        phase = Phase.IDLE;
        RIDERS.clear();
        PUT.clear();
        BALES.clear();
        BALES_COMING.clear();
        rival = null;
        jockey = null;
        open = 1;
        champion = false;
        owed = false;
        OFFERED.clear();
        met = false;
        java.util.Arrays.fill(QUALITY, 0);
        PURSES.clear();
        java.util.Arrays.fill(LOST, 0);
        WINS.clear();
        BEST.clear();
        Boards.forget();
    }

    /** Everybody who is in The Frontier rides, on their own horse, which is the same as every other. */
    public static void start(ServerLevel level, int which, List<ServerPlayer> players) {
        if (phase != Phase.IDLE) end(level, false);
        if (players.isEmpty()) return;
        Boards.wipe("odds_on_says");
        saidAt = -1;
        heat = which;
        course = Course.heat(heat);
        clock = 0;
        rivalAlong = 0;
        rivalHome = -1;
        burn = 0;
        rest = 30;
        sinceBale = 0;
        gateShut = false;
        rivalSlower = Math.min(EASIEST, EASIER * LOST[heat]);
        RIDERS.clear();
        int lane = 0;
        for (ServerPlayer player : players) {
            Rider rider = new Rider(player);
            RIDERS.put(rider.id, rider);
            FrontierHorse horse = FrontierWalk.horse(level, player);
            Vec3 at = FrontierWalk.world(Ranch.LINE_X - 2.5, F + 1, Ranch.MID_Z + Ranch.BEND - 3 + lane++ % 4 * 2);
            player.stopRiding();
            horse.ejectPassengers();
            horse.pace(0);
            horse.moveTo(at.x, at.y, at.z, -90, 0);
            player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), -90, 0);
            player.startRiding(horse, true);
            RanchCarrotItem.give(player, RanchCarrotItem.MOST);
        }
        if (heat == 3) cart(level);
        // The steeplechase's two fences across the track, which the other heats gallop straight through.
        if (heat == 2) for (int[] fence : Course.TRACK_FENCES) for (int k = -5; k <= 5; k++) {
            BlockPos at = BlockPos.containing(FrontierWalk.world(fence[0], F + 1, fence[1] + k));
            if (level.getBlockState(at).isAir()) put(level, at, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        rival(level);
        // Heat 3 is won already and only he is left to settle with.
        if (heat == 3 && owed) {
            counts = COUNT;
            for (Rider rider : RIDERS.values()) rider.home = 0;
            Map<UUID, ServerPlayer> present = new HashMap<>();
            for (ServerPlayer player : players) present.put(player.getUUID(), player);
            startDuel(level, present);
            return;
        }
        Hoops.raise(level, course);
        // The first time a party meets him he comes in with a film, as a boss does, while the count runs.
        counts = COUNT;
        if (!met && rival != null && jockey != null) {
            met = true;
            counts = COUNT + FILM;
            int lead = com.killclaude.camera.Intro.of(jockey).lead();
            rival.comesIn(lead, "", 28);
            jockey.comesIn(lead, "start", 28);
            com.killclaude.camera.Films.enters(jockey, players);
        }
        phase = Phase.COUNT;
        board(level);
    }

    // ---- He is the way in (james, 2026-12-29: "starting by using a button is also lame") ----------

    /** Where he waits between heats: in front of the gate, facing whoever comes up to it. */
    static final double HOST_X = 84, HOST_Z = Ranch.MID_Z + 0.5;
    /** How long his offer stands after the first right click, in ticks. */
    public static final int OFFER = 240;
    private static boolean hosts;
    private static int hostClock, saidAt = -1;
    private static final Map<UUID, Integer> OFFERED = new HashMap<>();

    /**
     * Between heats he waits at the gate on his horse, and a right click on either talks to him: the first has him say what is
     * next, the second takes him up on it.
     *
     * @param wanted whether there is anything left to ride
     * @param start  what taking him up on it does
     */
    public static void host(ServerLevel level, List<ServerPlayer> here, boolean wanted, java.util.function.Consumer<ServerPlayer> start) {
        if (phase != Phase.IDLE) return;
        hostClock++;
        boolean there = rival != null && rival.isAlive() && jockey != null && jockey.isAlive() && rival.level() == level;
        if (!wanted || here.isEmpty()) {
            if (there) {
                rival.discard();
                jockey.discard();
            }
            return;
        }
        if (!there) {
            hosts = true;
            rival(level);
            hosts = false;
            if (rival == null || jockey == null) return;
            rivalPlays("idle", "idle");
            java.util.function.Consumer<ServerPlayer> used = player -> talk(player, start);
            rival.talks(used);
            jockey.talks(used);
        }
        if (hostClock % 20 == 0) for (ServerPlayer player : here) {
            Vec3 at = FrontierWalk.local(player.position());
            if (Math.hypot(at.x - HOST_X, at.z - HOST_Z) < 8 && !OFFERED.containsKey(player.getUUID())) player.displayClientMessage(Component.translatable("killclaude.frontier.host.hint", Component.keybind("key.use")), true);
        }
        OFFERED.values().removeIf(since -> hostClock - since > OFFER);
        if (saidAt >= 0 && hostClock - saidAt > OFFER) {
            Boards.wipe("odds_on_says");
            saidAt = -1;
        }
    }

    private static void talk(ServerPlayer player, java.util.function.Consumer<ServerPlayer> start) {
        if (phase != Phase.IDLE) return;
        String what = owed ? "duel" : String.valueOf(open);
        if (OFFERED.remove(player.getUUID()) != null) {
            start.accept(player);
            return;
        }
        OFFERED.put(player.getUUID(), hostClock);
        if (jockey != null) jockey.act("start");
        player.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1, 0.7f);
        // What he says stands over his head, where everybody reads it.
        Boards.write(player.serverLevel(), "odds_on_says", new Vec3(HOST_X - 0.8, F + 3.1, HOST_Z - 1.8), 90, 0.75f, List.of(Component.translatable("killclaude.frontier.host." + what).withStyle(ChatFormatting.YELLOW)), true);
        saidAt = hostClock;
        player.displayClientMessage(Component.translatable("killclaude.frontier.host.again." + (owed ? "duel" : "heat"), Component.keybind("key.use"), open).withStyle(ChatFormatting.GOLD), true);
    }

    /** For a robot: a right click on him. */
    public static void talkForTest(ServerPlayer player) {
        if (jockey != null) jockey.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private static void rival(ServerLevel level) {
        if (rival != null) rival.discard();
        if (jockey != null) jockey.discard();
        rival = FrontierModule.TIN_MACHINE.get().create(level);
        jockey = FrontierModule.TIN_MACHINE.get().create(level);
        if (rival == null || jockey == null) return;
        rival.kind("clockwork_horse");
        jockey.kind("odds_on");
        jockey.setCustomName(Component.translatable("killclaude.frontier.odds_on"));
        jockey.setCustomNameVisible(true);
        if (hosts) place(level, HOST_X, HOST_Z, -1, 0);
        else moveRival(level);
        level.addFreshEntity(rival);
        level.addFreshEntity(jockey);
    }

    /** The same loop on horse and rider, which are made to go together. */
    private static void rivalPlays(String horse, String rider) {
        if (rival != null) rival.loop(horse);
        if (jockey != null) jockey.loop(rider);
    }

    private static void moveRival(ServerLevel level) {
        double[] at = course.at(rivalAlong);
        // Beside the riders at the start, then on the line.
        double aside = Math.max(0, 1 - rivalAlong / 12) * 3.5;
        place(level, at[0] - at[3] * aside, at[1] + at[2] * aside, at[2], at[3]);
    }

    /** Him and his horse at this place in the land, going this way. */
    private static void place(ServerLevel level, double lx, double lz, double hx, double hz) {
        if (rival == null || jockey == null) return;
        double[] at = {lx, lz, hx, hz};
        Vec3 world = FrontierWalk.world(lx, 0, lz);
        int x = (int) Math.floor(world.x), z = (int) Math.floor(world.z), y = Frontier.ORIGIN.getY() + F + 5;
        while (y > Frontier.ORIGIN.getY() + F - 4 && level.getBlockState(new BlockPos(x, y - 1, z)).getCollisionShape(level, new BlockPos(x, y - 1, z)).isEmpty()) y--;
        float yaw = (float) Math.toDegrees(Math.atan2(-at[2], at[3]));
        rival.moveTo(world.x, y, world.z, yaw, 0);
        jockey.moveTo(world.x, y + SADDLE, world.z, yaw, 0);
    }

    public static void tick(ServerLevel level, List<ServerPlayer> here) {
        if (phase == Phase.IDLE) return;
        clock++;
        Map<UUID, ServerPlayer> present = new HashMap<>();
        for (ServerPlayer player : here) present.put(player.getUUID(), player);
        RIDERS.keySet().removeIf(id -> !present.containsKey(id));
        if (RIDERS.isEmpty()) {
            end(level, false);
            return;
        }
        switch (phase) {
            case COUNT -> count(level, present);
            case RUN -> run(level, present);
            case DUEL -> duel(level, present);
            case OVER -> {
                if (clock > AFTER) end(level, true);
            }
            default -> {}
        }
    }

    private static void count(ServerLevel level, Map<UUID, ServerPlayer> present) {
        int left = counts - clock;
        // His pistol goes off at 0.8 of the 1.4 s it takes him to raise it.
        if (left == 16 && jockey != null) jockey.act("start");
        if (left % 20 == 0 && left > 0 && left <= 60) {
            for (Rider rider : RIDERS.values()) {
                ServerPlayer player = present.get(rider.id);
                Boards.title(player, Component.literal(String.valueOf(left / 20)).withStyle(ChatFormatting.WHITE), Component.translatable("killclaude.frontier.derby.heat." + heat), 18);
                player.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1, 1);
            }
        }
        if (left > 0) return;
        for (Rider rider : RIDERS.values()) {
            ServerPlayer player = present.get(rider.id);
            Boards.title(player, Component.translatable("killclaude.frontier.derby.go").withStyle(ChatFormatting.GOLD), Component.empty(), 14);
            player.playNotifySound(SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1, 1);
            if (player.getVehicle() instanceof FrontierHorse horse) horse.pace(100);
        }
        // His starting pistol, which is all he ever wanted to fire.
        level.sendParticles(ParticleTypes.POOF, rival.getX(), rival.getY() + 3, rival.getZ(), 8, 0.1, 0.2, 0.1, 0.02);
        phase = Phase.RUN;
        clock = 0;
        rivalPlays("gallop", "gallop");
    }

    private static void run(ServerLevel level, Map<UUID, ServerPlayer> present) {
        if (rivalHome < 0) rideRival(level, present);
        bales(level);
        boolean allHome = true;
        for (Rider rider : RIDERS.values()) {
            ServerPlayer player = present.get(rider.id);
            if (rider.home >= 0) continue;
            allHome = false;
            Vec3 at = FrontierWalk.local(player.position());
            double was = rider.along;
            rider.along = course.follow(rider.along, at.x, at.z);
            Hoops.show(level, player, was, rider.along, clock);
            if (player.getVehicle() instanceof FrontierHorse horse) {
                over(level, player, horse, rider, at);
                if (rider.slowed > 0 && --rider.slowed == 0) horse.pace(100);
            }
            if (rider.along >= course.length() - 0.6) {
                rider.home = clock;
                level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, 1);
            }
            if (clock % 4 == 0) player.displayClientMessage(hud(rider), true);
        }
        Hoops.stand(level, RIDERS.values().stream().filter(rider -> rider.home < 0).mapToDouble(rider -> rider.along).toArray());
        if (clock % 10 == 0) board(level);
        boolean beaten = RIDERS.values().stream().anyMatch(rider -> rider.home >= 0 && (rivalHome < 0 || rider.home <= rivalHome));
        // Over when everybody is home, or a while after he is, or when somebody beat him and he is home too.
        if (allHome && (rivalHome >= 0 || beaten) || rivalHome >= 0 && clock > rivalHome + 20 * 20 || clock > TOO_LONG) finish(level, present, beaten);
    }

    private static void rideRival(ServerLevel level, Map<UUID, ServerPlayer> present) {
        Course.Stretch kind = course.kind(rivalAlong);
        boolean straight = kind == Course.Stretch.ROCKET;
        if (burn > 0) burn--;
        else if (rest > 0) rest--;
        // The white flash, a second before it fires: sit behind him then and you are pulled along.
        if (straight && burn == 0 && rest == WARN) {
            level.sendParticles(ParticleTypes.FLASH, rival.getX(), rival.getY() + 1.2, rival.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, rival.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.HOSTILE, 2, 0.7f);
        }
        if (straight && burn == 0 && rest == 0) {
            burn = BURN;
            rest = REST;
            level.playSound(null, rival.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 2, 0.8f);
            for (Rider rider : RIDERS.values()) {
                ServerPlayer player = present.get(rider.id);
                if (rider.home < 0 && rider.along < rivalAlong && rider.along > rivalAlong - 9 && player.getVehicle() instanceof FrontierHorse horse) {
                    horse.burst();
                    player.displayClientMessage(Component.translatable("killclaude.frontier.derby.pulled").withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
        if (!straight) burn = 0;
        // The second of warning is his `rocket`, which is as long; then the burn.
        boolean warns = straight && burn == 0 && rest > 0 && rest <= WARN;
        rivalPlays(burn > 0 ? "boost" : warns ? "rocket" : "gallop", burn > 0 ? "boost" : warns ? "rocket" : "gallop");
        double pace = (burn > 0 ? ROCKET : kind == Course.Stretch.SLOW ? SLOW : PACE) * (1 - rivalSlower);
        // Clockwork does not jump: at every fence and at the water his horse gathers itself and hops, and a rider who jumps well gains on him there.
        if (heat == 2) {
            double[] here = course.at(rivalAlong);
            for (int[] jump : Course.JUMPS) {
                double away = jump[2] == 1 ? Math.abs(here[1] - jump[1] - 0.5) : Math.abs(here[0] - jump[0] - 0.5), beside = jump[2] == 1 ? Math.abs(here[0] - jump[0]) : Math.abs(here[1] - jump[1]);
                if (away < HOP_NEAR && beside < 8) pace = Math.min(pace, HOP * (1 - rivalSlower));
            }
        }
        rivalAlong += pace / 20;
        if (burn > 0) level.sendParticles(ParticleTypes.FLAME, rival.getX(), rival.getY() + 1, rival.getZ(), 3, 0.15, 0.15, 0.15, 0.01);
        if (kind == Course.Stretch.BALES && ++sinceBale >= BALE_EVERY) {
            sinceBale = 0;
            if (jockey != null) jockey.act("attack_bale");
            double[] behind = course.at(rivalAlong - 2.5);
            BALES_COMING.put(BlockPos.containing(FrontierWalk.world(behind[0], F + 1, behind[1])), clock + BALE_WARN);
        }
        // Coming home ahead in the last heat, he shuts the gate behind him.
        if (heat == 3 && !gateShut && rivalAlong > Course.gateBack(course)) shutGate(level, present);
        if (rivalAlong >= course.length()) {
            rivalAlong = course.length();
            rivalHome = clock;
        }
        moveRival(level);
    }

    /** Where the hay cart stands in the last heat: south of the gate, against the fence. */
    public static final int CART_Z = Ranch.MID_Z + 5, GATE_X = Course.GATE_X, GATE_Z = Ranch.MID_Z;

    /**
     * The hay cart of the last heat (README §5b): hay against the outside of the fence beside the gate, as high as a horse steps,
     * so that whoever comes home after he has shut the gate rides up it and over the fence without having to jump.
     */
    private static void cart(ServerLevel level) {
        for (int z = CART_Z - 1; z <= CART_Z + 1; z++) {
            // The fence follows the bend, so it is looked for on each line.
            int fence = -1;
            for (int x = Course.GATE_X - 8; x <= Course.GATE_X + 4 && fence < 0; x++) {
                if (level.getBlockState(BlockPos.containing(FrontierWalk.world(x, F + 1, z))).getBlock() instanceof net.minecraft.world.level.block.FenceBlock) fence = x;
            }
            if (fence < 0) continue;
            for (int x = fence - 3; x < fence; x++) {
                BlockPos at = BlockPos.containing(FrontierWalk.world(x, F + 1, z));
                if (level.getBlockState(at).isAir()) put(level, at, Blocks.HAY_BLOCK.defaultBlockState());
            }
        }
    }

    /** Coming home ahead in the last heat, he shuts the gate behind him. */
    private static void shutGate(ServerLevel level, Map<UUID, ServerPlayer> present) {
        gateShut = true;
        for (int z = Ranch.MID_Z - 2; z <= Ranch.MID_Z + 2; z++) put(level, BlockPos.containing(FrontierWalk.world(Course.GATE_X - 1, F + 1, z)), Blocks.BIRCH_FENCE.defaultBlockState());
        if (rival != null) level.playSound(null, rival.blockPosition(), SoundEvents.FENCE_GATE_CLOSE, SoundSource.HOSTILE, 3, 0.8f);
        for (Rider rider : RIDERS.values()) {
            ServerPlayer player = present.get(rider.id);
            if (player != null && rider.home < 0) Boards.title(player, Component.translatable("killclaude.frontier.derby.gate").withStyle(ChatFormatting.RED), Component.translatable("killclaude.frontier.derby.gate.sub"), 50);
        }
    }

    /** For the robot: he shuts the gate now, wherever he is, to see the way over the cart ridden. */
    public static void shutGateForTest(ServerLevel level) {
        if (phase == Phase.RUN && heat == 3 && !gateShut) shutGate(level, Map.of());
    }

    /** A white square, and a second later a bale lies on it. */
    private static void bales(ServerLevel level) {
        BALES_COMING.entrySet().removeIf(entry -> {
            BlockPos at = entry.getKey();
            if (clock < entry.getValue()) {
                if (level.getBlockState(at).isAir()) put(level, at, Blocks.WHITE_CARPET.defaultBlockState());
                return false;
            }
            level.setBlockAndUpdate(at, Blocks.HAY_BLOCK.defaultBlockState());
            BALES.add(at);
            return true;
        });
    }

    /** Riding over a bale costs two carrots and your pace for a second. Jumping it gives one back. */
    private static void over(ServerLevel level, ServerPlayer player, FrontierHorse horse, Rider rider, Vec3 local) {
        for (BlockPos bale : BALES) {
            if (rider.bales.contains(bale) || Math.abs(horse.getX() - bale.getX() - 0.5) > 1.1 || Math.abs(horse.getZ() - bale.getZ() - 0.5) > 1.1) continue;
            rider.bales.add(bale);
            if (horse.getY() > bale.getY() + 1.25) {
                RanchCarrotItem.give(player, 1);
                level.playSound(null, horse.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1, 1.3f);
            } else {
                RanchCarrotItem.take(player, 2);
                horse.pace(45);
                rider.slowed = 20;
                level.playSound(null, horse.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 1.5f, 0.7f);
            }
            return;
        }
    }

    private static void put(ServerLevel level, BlockPos at, BlockState state) {
        PUT.putIfAbsent(at.immutable(), level.getBlockState(at));
        level.setBlockAndUpdate(at, state);
    }

    /** Where everybody is, first to last, Odds-On among them. */
    private static List<Object[]> order() {
        List<Object[]> out = new ArrayList<>();
        for (Rider rider : RIDERS.values()) out.add(new Object[] {rider.name, rider.home >= 0 ? 1e9 - rider.home : rider.along, rider.home, false});
        out.add(new Object[] {null, rivalHome >= 0 ? 1e9 - rivalHome - 0.5 : rivalAlong, rivalHome, true});
        out.sort(Comparator.comparingDouble(row -> -(double) row[1]));
        return out;
    }

    private static Component hud(Rider rider) {
        List<Object[]> order = order();
        int place = 1;
        for (Object[] row : order) {
            if (rider.name.equals(row[0])) break;
            place++;
        }
        double gap = rider.along - rivalAlong;
        net.minecraft.network.chat.MutableComponent line = Component.translatable("killclaude.frontier.derby.hud", place, order.size(), Boards.time(clock),
                Component.translatable(gap >= 0 ? "killclaude.frontier.derby.ahead" : "killclaude.frontier.derby.behind", (int) Math.abs(gap)).withStyle(gap >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        // In a party, every other rider too: how many blocks they are ahead of you, or behind.
        for (Rider other : RIDERS.values()) {
            if (other == rider) continue;
            int lead = (int) Math.round(other.along - rider.along);
            line.append(Component.translatable("killclaude.frontier.rival", other.name, (lead > 0 ? "+" : "") + lead).withStyle(lead > 0 ? ChatFormatting.RED : ChatFormatting.GREEN));
        }
        return line;
    }

    /** For a test: what somebody's own screen says, as plain words. */
    static String hudOf(ServerPlayer player) {
        Rider rider = RIDERS.get(player.getUUID());
        return rider == null ? "" : hud(rider).getString();
    }

    /** The chalk board in the infield, written on both sides. */
    private static void board(ServerLevel level) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("killclaude.frontier.derby.heat." + heat).withStyle(ChatFormatting.BOLD));
        int place = 1;
        for (Object[] row : order()) {
            Component name = (boolean) row[3] ? Component.translatable("killclaude.frontier.odds_on").withStyle(ChatFormatting.GRAY) : Component.literal((String) row[0]).withStyle(ChatFormatting.YELLOW);
            int home = (int) row[2];
            lines.add(Component.literal(place++ + ". ").append(name).append(home >= 0 ? "  " + Boards.time(home) : ""));
        }
        Integer best = BEST.getOrDefault(heat, Map.of()).values().stream().min(Integer::compare).orElse(null);
        if (best != null) lines.add(Component.translatable("killclaude.frontier.record", Boards.time(best)).withStyle(ChatFormatting.AQUA));
        // And the best anybody here has ever ridden it, from their profile.
        List<ServerPlayer> here = RIDERS.keySet().stream().map(id -> level.getServer().getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).toList();
        Object[] ever = GameRecords.bestOf(here, GameRecords.heat(heat));
        if (ever != null) lines.add(Component.translatable("killclaude.frontier.record.ever", ever[0], Boards.time((int) ever[1])).withStyle(ChatFormatting.LIGHT_PURPLE));
        Vec3 at = new Vec3(Ranch.BOARD_X + 0.5, F + 2.6, Ranch.BOARD_Z + 0.5);
        Boards.write(level, "derby_south", at.add(0, 0, 0.56), 0, 1.5f, lines);
        Boards.write(level, "derby_north", at.add(0, 0, -0.56), 180, 1.5f, lines);
    }

    private static void finish(ServerLevel level, Map<UUID, ServerPlayer> present, boolean beaten) {
        phase = Phase.OVER;
        int now = clock;
        clock = 0;
        lastWon = beaten;
        rivalPlays(beaten ? "idle" : "happy", beaten ? "beaten" : "happy");
        Rider winner = RIDERS.values().stream().filter(rider -> rider.home >= 0).min(Comparator.comparingInt(rider -> rider.home)).orElse(null);
        if (beaten) {
            // How well it went, for the pay (README §5): 1 at a dead heat, 1.5 for a tenth faster than he is. He may not be home yet.
            double his = rivalHome >= 0 ? rivalHome : rivalAlong < 1 ? 2.0 * now : now * course.length() / rivalAlong;
            QUALITY[heat] = Math.max(1, Math.min(1.5, 1 + 5 * (his / Math.max(1, winner.home) - 1)));
            if (RIDERS.size() > 1) PURSES.add(winner.id);
            WINS.merge(winner.name, 1, Integer::sum);
            open = Math.max(open, Math.min(3, heat + 1));
            LOST[heat] = 0;
        } else LOST[heat]++;
        for (Rider rider : RIDERS.values()) {
            if (rider.home >= 0) BEST.computeIfAbsent(heat, k -> new HashMap<>()).merge(rider.name, rider.home, Math::min);
            ServerPlayer player = present.get(rider.id);
            if (rider.home >= 0) GameRecords.made(player, GameRecords.heat(heat), rider.home);
            Component small = beaten ? Component.translatable("killclaude.frontier.derby.won_by", winner.name, Boards.time(winner.home))
                    : Component.translatable("killclaude.frontier.derby.again", (int) Math.round(Math.min(EASIEST, EASIER * LOST[heat]) * 100));
            Boards.title(player, Component.translatable(beaten ? "killclaude.frontier.derby.won" : "killclaude.frontier.derby.lost").withStyle(beaten ? ChatFormatting.GOLD : ChatFormatting.RED), small, 70);
            for (Object[] row : order()) {
                int home = (int) row[2];
                Component name = (boolean) row[3] ? Component.translatable("killclaude.frontier.odds_on") : Component.literal((String) row[0]);
                player.sendSystemMessage(Component.empty().append(name).append(": ").append(home >= 0 ? Component.literal(Boards.time(home)) : Component.translatable("killclaude.frontier.derby.not_home")));
            }
            if (player.getVehicle() instanceof FrontierHorse horse) horse.pace(100);
        }
        board(level);
        // He does not take the last heat well.
        if (beaten && heat == 3) startDuel(level, present);
    }

    // ---- The showdown: he is a sore loser (james, 2026-12-29) ---------------------------------------

    /** What he is doing in it. He can only be hit while {@code WINDED}. */
    public enum Duel { ANGRY, TURN, AIM, CHARGE, WINDED }

    /** Inside the track's outer fence, with the rails of the infield down: the room he has. */
    static final double ARENA = Ranch.BEND + Ranch.HALF_WIDE - 1.5;
    /** Blocks a second of his charge, how near it has to pass to throw somebody, how near a spurred horse has to come to hit him. */
    static final double CHARGE = 22, BUMP = 1.9, RAM = 2.8;
    static final float BUMP_HURTS = 4;
    /** Ticks: angry, turning to somebody, the warning before a charge, how long before it ends his line is fixed, and out of breath. */
    static final int ANGRY = 60, TURN = 26, AIM = 30, LOCK = 7, WINDED = 70;

    private static Duel duel = Duel.ANGRY;
    private static int duelClock, duelHits, duelNeeds, charges, marks;
    /** Heat 3 is won in this run and he is not beaten yet: its button goes straight to him. */
    private static boolean owed;
    private static double hisX, hisZ, dirX = 1, dirZ, gone, goes;
    private static final Set<UUID> BUMPED = new HashSet<>();

    /** The middle of the ranch, and whether a place in the land is inside the room he has. */
    public static final double MID_X = (Ranch.WEST + Ranch.EAST) / 2.0;

    public static boolean inArena(double x, double z) {
        return Ranch.ring(x, z) < ARENA;
    }

    public static Duel duel() {
        return duel;
    }

    /** {x, z} of him in the land, and the way he faces or charges. */
    public static double[] duelAt() {
        return new double[] {hisX, hisZ, dirX, dirZ};
    }

    public static int duelHits() {
        return duelHits;
    }

    /** For a robot and the playground: straight to the showdown, as if the last heat had just been won. */
    public static void duelForTest(ServerLevel level, List<ServerPlayer> players) {
        if (phase != Phase.IDLE) end(level, false);
        owed = true;
        open = 3;
        start(level, 3, players);
    }

    private static void startDuel(ServerLevel level, Map<UUID, ServerPlayer> present) {
        phase = Phase.DUEL;
        owed = true;
        duel = Duel.ANGRY;
        duelClock = 0;
        duelHits = 0;
        marks = 0;
        charges = 1;
        duelNeeds = Math.min(6, 3 + RIDERS.size());
        double[] at = course.at(rivalAlong);
        hisX = at[0];
        hisZ = at[1];
        dirX = at[2];
        dirZ = at[3];
        // He may be far out on the land when the heat is won: then he comes in through the smoke.
        if (Ranch.ring(hisX, hisZ) > ARENA - 2) {
            hisX = Ranch.EAST - 6;
            hisZ = Ranch.MID_Z;
            Vec3 in = FrontierWalk.world(hisX, F + 2, hisZ);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, in.x, in.y, in.z, 40, 0.8, 1, 0.8, 0.02);
        }
        Hoops.clear();
        // Nobody rides away from this, and nothing stands in its way: the gate is shut, the rails and the bales are down.
        if (!gateShut) shutGate(level, Map.of());
        for (BlockPos bale : BALES) level.setBlockAndUpdate(bale, Blocks.AIR.defaultBlockState());
        BALES.clear();
        BALES_COMING.clear();
        for (int x = Ranch.WEST - 36; x <= Ranch.EAST + 36; x++) for (int z = Ranch.MID_Z - 36; z <= Ranch.MID_Z + 36; z++) {
            if (Ranch.ring(x + 0.5, z + 0.5) > Ranch.BEND + Ranch.HALF_WIDE) continue;
            for (int y = F + 1; y <= F + 2; y++) {
                BlockPos pos = BlockPos.containing(FrontierWalk.world(x, y, z));
                if (level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.FenceBlock) put(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
        level.playSound(null, BlockPos.containing(FrontierWalk.world(hisX, F + 2, hisZ)), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3, 1.3f);
        if (jockey != null) jockey.act("hurt");
        rivalPlays("overheat", "overheat");
        for (Rider rider : RIDERS.values()) {
            ServerPlayer player = present.get(rider.id);
            if (player == null) continue;
            Boards.title(player, Component.translatable("killclaude.frontier.duel").withStyle(ChatFormatting.RED), Component.translatable("killclaude.frontier.duel.sub", Component.keybind("key.sprint")), 70);
            RanchCarrotItem.give(player, RanchCarrotItem.MOST);
            if (player.getVehicle() instanceof FrontierHorse horse) horse.pace(100);
        }
    }

    private static void duel(ServerLevel level, Map<UUID, ServerPlayer> present) {
        duelClock++;
        List<ServerPlayer> foes = new ArrayList<>();
        for (Rider rider : RIDERS.values()) if (present.get(rider.id) != null && present.get(rider.id).isAlive()) foes.add(present.get(rider.id));
        if (foes.isEmpty()) {
            end(level, false);
            return;
        }
        ServerPlayer mark = foes.get(Math.floorMod(marks, foes.size()));
        Vec3 to = FrontierWalk.local(mark.position());
        switch (duel) {
            case ANGRY -> {
                face(to, 1);
                if (duelClock >= ANGRY) turn();
            }
            case TURN -> {
                face(to, 0.25);
                if (duelClock >= (charges > 1 ? TURN / 2 : TURN)) {
                    duel = Duel.AIM;
                    duelClock = 0;
                    rivalPlays("rocket", "rocket");
                    level.playSound(null, rival.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.HOSTILE, 3, 0.7f);
                    level.sendParticles(ParticleTypes.FLASH, rival.getX(), rival.getY() + 1.2, rival.getZ(), 1, 0, 0, 0, 0);
                }
            }
            case AIM -> {
                int aim = Math.max(18, AIM - 4 * duelHits);
                if (duelClock <= aim - LOCK) face(to, 1);
                // His line on the ground, red, as far as he will go.
                if (duelClock % 2 == 0) for (double d = 2; d < 40; d += 1.5) {
                    if (Ranch.ring(hisX + dirX * d, hisZ + dirZ * d) > ARENA) break;
                    Vec3 dot = FrontierWalk.world(hisX + dirX * d, 0, hisZ + dirZ * d);
                    level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.15f, 0.1f), 1.6f), dot.x, rival.getY() + 0.3, dot.z, 1, 0, 0, 0, 0);
                }
                if (duelClock >= aim) {
                    duel = Duel.CHARGE;
                    duelClock = 0;
                    gone = 0;
                    goes = Math.max(18, Math.hypot(to.x - hisX, to.z - hisZ) + 10);
                    BUMPED.clear();
                    rivalPlays("boost", "boost");
                    level.playSound(null, rival.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.HOSTILE, 3, 0.8f);
                }
            }
            case CHARGE -> {
                double step = (CHARGE + 2 * duelHits) / 20;
                if (gone >= goes || Ranch.ring(hisX + dirX * step, hisZ + dirZ * step) > ARENA) {
                    marks++;
                    if (--charges > 0) turn();
                    else {
                        duel = Duel.WINDED;
                        duelClock = 0;
                        rivalPlays("overheat", "overheat");
                        level.playSound(null, rival.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 3, 0.8f);
                        // Nobody is left without a carrot for it.
                        for (ServerPlayer foe : foes) if (RanchCarrotItem.count(foe) == 0) RanchCarrotItem.give(foe, 1);
                    }
                    break;
                }
                hisX += dirX * step;
                hisZ += dirZ * step;
                gone += step;
                level.sendParticles(ParticleTypes.FLAME, rival.getX(), rival.getY() + 1, rival.getZ(), 4, 0.2, 0.2, 0.2, 0.01);
                for (ServerPlayer foe : foes) {
                    Vec3 at = FrontierWalk.local(foe.position());
                    if (BUMPED.contains(foe.getUUID()) || Math.hypot(at.x - hisX, at.z - hisZ) > BUMP || Math.abs(foe.getY() - rival.getY()) > 3) continue;
                    BUMPED.add(foe.getUUID());
                    bump(level, foe);
                }
            }
            case WINDED -> {
                if (duelClock % 3 == 0) level.sendParticles(ParticleTypes.LARGE_SMOKE, rival.getX(), rival.getY() + 2.2, rival.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
                for (ServerPlayer foe : foes) {
                    Vec3 at = FrontierWalk.local(foe.position());
                    if (!(foe.getVehicle() instanceof FrontierHorse horse) || !horse.bursting() || Math.hypot(at.x - hisX, at.z - hisZ) > RAM) continue;
                    rammed(level, foe, present);
                    return;
                }
                if (duelClock >= WINDED) {
                    charges = duelHits >= 2 ? 2 : 1;
                    turn();
                }
            }
            default -> {}
        }
        place(level, hisX, hisZ, dirX, dirZ);
        if (duelClock % 4 == 0) for (ServerPlayer foe : foes) foe.displayClientMessage(duelHud(foe), true);
    }

    private static void turn() {
        duel = Duel.TURN;
        duelClock = 0;
        rivalPlays("idle", "idle");
    }

    /** Towards somebody, all the way or a part of it. */
    private static void face(Vec3 to, double much) {
        double dx = to.x - hisX, dz = to.z - hisZ, far = Math.hypot(dx, dz);
        if (far < 0.5) return;
        double x = dirX + (dx / far - dirX) * much, z = dirZ + (dz / far - dirZ) * much, len = Math.hypot(x, z);
        if (len < 0.01) return;
        dirX = x / len;
        dirZ = z / len;
    }

    /** His charge met somebody: off the horse, a little hurt, thrown aside. */
    private static void bump(ServerLevel level, ServerPlayer foe) {
        foe.stopRiding();
        foe.hurt(level.damageSources().generic(), BUMP_HURTS);
        Vec3 at = FrontierWalk.local(foe.position());
        // To the side of his line that they are on already.
        double side = (at.x - hisX) * -dirZ + (at.z - hisZ) * dirX >= 0 ? 1 : -1;
        foe.setDeltaMovement(-dirZ * side * 0.9 + dirX * 0.4, 0.55, dirX * side * 0.9 + dirZ * 0.4);
        foe.hurtMarked = true;
        level.playSound(null, foe.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 2, 0.7f);
        Boards.title(foe, Component.empty(), Component.translatable("killclaude.frontier.duel.bumped").withStyle(ChatFormatting.RED), 40);
    }

    /** A spurred horse met him while he was out of breath. */
    private static void rammed(ServerLevel level, ServerPlayer by, Map<UUID, ServerPlayer> present) {
        duelHits++;
        if (jockey != null) jockey.act("hurt");
        level.playSound(null, rival.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2, 1.2f);
        level.sendParticles(ParticleTypes.CRIT, rival.getX(), rival.getY() + 2, rival.getZ(), 40, 0.6, 0.8, 0.6, 0.5);
        level.sendParticles(ParticleTypes.EXPLOSION, rival.getX(), rival.getY() + 2, rival.getZ(), 1, 0, 0, 0, 0);
        // Knocked on the way the horse was going, as far as the fence lets him.
        Vec3 look = by.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() > 0.01) {
            look = look.normalize().scale(4);
            if (Ranch.ring(hisX + look.x, hisZ + look.z) < ARENA) {
                hisX += look.x;
                hisZ += look.z;
            }
        }
        if (duelHits < duelNeeds) {
            charges = duelHits >= 2 ? 2 : 1;
            turn();
            place(level, hisX, hisZ, dirX, dirZ);
            return;
        }
        // Beaten: now the branch is won.
        owed = false;
        champion = true;
        phase = Phase.OVER;
        clock = 0;
        rivalPlays("idle", "beaten");
        place(level, hisX, hisZ, dirX, dirZ);
        level.sendParticles(ParticleTypes.FIREWORK, rival.getX(), rival.getY() + 3, rival.getZ(), 60, 1, 1, 1, 0.2);
        level.playSound(null, rival.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 3, 0.8f);
        for (Rider rider : RIDERS.values()) {
            ServerPlayer player = present.get(rider.id);
            if (player != null) Boards.title(player, Component.translatable("killclaude.frontier.duel.won").withStyle(ChatFormatting.GOLD), Component.translatable("killclaude.frontier.duel.won.sub", by.getGameProfile().getName()), 70);
        }
    }

    private static Component duelHud(ServerPlayer foe) {
        StringBuilder pips = new StringBuilder();
        for (int i = 0; i < duelNeeds; i++) pips.append(i < duelNeeds - duelHits ? "◆" : "◇");
        Component says = switch (duel) {
            case WINDED -> Component.translatable(foe.getVehicle() instanceof FrontierHorse ? "killclaude.frontier.duel.ram" : "killclaude.frontier.duel.mount", Component.keybind("key.sprint")).withStyle(ChatFormatting.GOLD);
            case AIM, CHARGE -> Component.translatable("killclaude.frontier.duel.dodge").withStyle(ChatFormatting.RED);
            default -> Component.translatable(foe.getVehicle() instanceof FrontierHorse ? "killclaude.frontier.duel.wait" : "killclaude.frontier.duel.mount", Component.keybind("key.sprint"));
        };
        return Component.translatable("killclaude.frontier.odds_on").append(" " + pips + " · ").append(says);
    }

    /** Everything a heat put into the world goes again. */
    private static void end(ServerLevel level, boolean ranOut) {
        PUT.forEach(level::setBlockAndUpdate);
        PUT.clear();
        Hoops.clear();
        for (BlockPos bale : BALES) level.setBlockAndUpdate(bale, Blocks.AIR.defaultBlockState());
        BALES.clear();
        BALES_COMING.clear();
        if (rival != null) rival.discard();
        if (jockey != null) jockey.discard();
        rival = null;
        jockey = null;
        for (UUID id : RIDERS.keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.getVehicle() instanceof FrontierHorse horse) horse.pace(100);
        }
        RIDERS.clear();
        phase = Phase.IDLE;
    }

    /** How far along the heat's line somebody is, and when they came home (-1 if not yet). */
    public static double along(ServerPlayer player) {
        Rider rider = RIDERS.get(player.getUUID());
        return rider == null ? 0 : rider.along;
    }

    public static int home(ServerPlayer player) {
        Rider rider = RIDERS.get(player.getUUID());
        return rider == null ? -1 : rider.home;
    }

    /** Whether the last heat that ended was won. */
    public static boolean lastWon() {
        return lastWon;
    }

    // ---- For tests ------------------------------------------------------------------------------

    public static double rivalAlong() {
        return rivalAlong;
    }

    public static int rivalHome() {
        return rivalHome;
    }

    public static Course course() {
        return course;
    }
}
