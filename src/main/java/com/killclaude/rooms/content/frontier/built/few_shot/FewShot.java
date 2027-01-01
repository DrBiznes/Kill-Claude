package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.Boards;
import com.killclaude.world.ArenaSession;
import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.content.frontier.FrontierWalk;
import com.killclaude.rooms.content.frontier.GameRecords;
import com.killclaude.rooms.content.frontier.TinEntity;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import io.redspace.irons_artifice.api.AmmoEvent;
import io.redspace.irons_artifice.api.GunAboutToShootEvent;
import io.redspace.irons_artifice.api.GunShootEvent;
import io.redspace.irons_artifice.item.GunItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Few-Shot, the shooting gallery (README §5a): three rounds of thirty shots, a mark to beat in each, one small gun for
 * everybody. Each round has a set of its own on the stage ({@link Sets}) and the targets that belong in it: bottles and
 * cans at the back bar, a train and what hides in the rocks on the rail line, and The Barker in a camp at night. Everybody shoots at once at the same targets, and a target is hit for whoever was first. A round is passed when
 * any one player reaches the mark; a round missed is run again with the mark 5% lower, down to 75%.
 *
 * <p>What is up when is a sheet worked out from the round's number alone, so that a mark means the same every time. A target's
 * box is ours; the {@link TinEntity} is only what it looks like.
 */
public final class FewShot {
    private FewShot() {}

    // ---- Numbers, all first guesses (README §10) -------------------------------------------------

    public static final int SHOTS = 30;
    /** The Pea Shooter: six in it, 0.8 s to load, and a fifth of a second between two shots. */
    public static final int LOADS = 6, RELOAD_TICKS = 16, BETWEEN_TICKS = 4;
    public static final double RANGE = 64;
    static final int[] MARK = {0, 1000, 2200, 2000}, LASTS = {0, 20 * 60, 20 * 60, 20 * 100};
    /**
     * A round missed lowers its mark by this much, down to half. The README said down to 75%, but worked out shot by shot somebody
     * who hits seven in ten passes the Barker's lowest only one try in three, and at six in ten almost never: nobody may be stuck
     * at a wool for good, so it goes on down.
     */
    static final double EASIER = 0.05, EASIEST = 0.5;
    static final int CAN = 10, CAN_IN_AIR = 30, GOLD = 150, BANDIT = 40, BANDIT_BEHIND = 80, WEED = 60, TOWNSFOLK = -100, STRONGBOX = 150, LANTERN = 20, PART = 60, CABINET = 300;
    /** A bottle, by its shelf: the top one has the fewest. */
    static final int[] SHELF = {20, 30, 50};
    /** A cork: what it costs to let the Barker's target stand. */
    static final float CORK = 3;
    static final int COUNT = 60, AFTER = 80;
    private static final int F = Frontier.FLOOR;

    /** Hits in a row: twice from the third, three times from the sixth, four times from the tenth. */
    public static int times(int streak) {
        return streak >= 10 ? 4 : streak >= 6 ? 3 : streak >= 3 ? 2 : 1;
    }

    public enum Phase { IDLE, COUNT, ROUND, OVER }

    private enum Kind { CAN, SHELF, GOLD, BANDIT, TOWNSFOLK, WEED, DYNAMITE, STRONGBOX, LANTERN, PART, CABINET }

    /** Something to shoot at: where it is now, how big, what it is worth, and the block that shows it. */
    private static final class Target {
        final Kind kind;
        int points;
        final double wide, high;
        Vec3 at;
        /** Ticks it still stands, or -1 for as long as the round. */
        int left = -1;
        /** Which shelf, which way it goes, which part of the Barker; and how old it is. */
        int row, age;
        double along;
        boolean flying, down;
        /** What is seen of it: tin, or a block or a cutout shown as it is. And how far over the box's foot that stands. */
        Entity look;
        double lookY;
        /** The bar of colour under somebody behind a rock: red to shoot, white to spare. */
        Entity strip;
        /** Which car of the train it rides, or -1. */
        int car = -1;
        /** Ticks before it can be hit: a target of the Barker's stands from 0.3 of its warning. */
        int wait;

        Target(Kind kind, int points, double wide, double high, Vec3 at) {
            this.kind = kind;
            this.points = points;
            this.wide = wide;
            this.high = high;
            this.at = at;
        }

        AABB box() {
            Vec3 world = FrontierWalk.world(at.x, at.y, at.z);
            return new AABB(world.x - 0.25, world.y, world.z - wide / 2, world.x + 0.25, world.y + high, world.z + wide / 2);
        }
    }

    private static final class Shooter {
        final UUID id;
        final String name;
        int score, shots = SHOTS, streak, hits, loading;

        Shooter(ServerPlayer player) {
            id = player.getUUID();
            name = player.getGameProfile().getName();
        }
    }

    private static boolean show = true;
    private static Phase phase = Phase.IDLE;
    private static int round, clock, mark;
    private static Random sheet;
    private static final Map<UUID, Shooter> SHOOTERS = new LinkedHashMap<>();
    private static final List<Target> TARGETS = new ArrayList<>();
    /** The Barker: where he is on his rail, which way he rolls, hits since the cabinet last opened, and his own parts to look at. */
    private static double barkerZ;
    private static int barkerWay = 1, sinceCabinet, nextAttack;
    private static TinEntity barker;
    /** What was hit and still lies there for a moment. */
    private static final Map<Entity, Integer> FOLDED = new HashMap<>();
    /** Whose cork is on the way from which target. */
    private static final Map<Target, UUID> AIMED = new HashMap<>();

    /** What the run remembers. */
    private static int open = 1;
    private static final int[] MISSED = new int[4];
    private static final Map<String, Integer> WINS = new HashMap<>();
    private static final Map<Integer, Map<String, Integer>> BEST = new HashMap<>();
    private static boolean lastPassed, champion;
    /** How well each passed round went, 1 to 1.5, and whose purse is still to be paid. */
    private static final double[] QUALITY = new double[4];
    public static final List<UUID> PURSES = new ArrayList<>();

    /** 0 for a branch passed at the bare marks, 1 for one passed half as well again or better: the three rounds together. */
    public static double quality() {
        return Math.max(0, Math.min(1, ((QUALITY[1] + QUALITY[2] + QUALITY[3]) / 3 - 1) / 0.5));
    }
    /** The Barker has come in with his film once this run. */
    private static boolean met;
    /** How long this round's count is: longer by his film when it plays. */
    private static int counts = COUNT;

    public static Phase phase() {
        return phase;
    }

    public static int round() {
        return round;
    }

    public static int mark() {
        return mark;
    }

    public static boolean lastPassed() {
        return lastPassed;
    }

    public static int score(ServerPlayer player) {
        Shooter shooter = SHOOTERS.get(player.getUUID());
        return shooter == null ? 0 : shooter.score;
    }

    public static int shotsLeft(ServerPlayer player) {
        Shooter shooter = SHOOTERS.get(player.getUUID());
        return shooter == null ? 0 : shooter.shots;
    }

    /** Where the best thing to shoot at from here is right now, in the world, or null: what a robot aims at. Never one of the townsfolk, nor anything behind one. */
    public static Vec3 best(Vec3 from) {
        return TARGETS.stream().filter(target -> target.points > 0 && !target.down && target.wait == 0 && clear(from, target)).max(Comparator.comparingInt(target -> target.points)).map(target -> target.box().getCenter()).orElse(null);
    }

    private static boolean clear(Vec3 from, Target wanted) {
        Vec3 to = from.add(wanted.box().getCenter().subtract(from).scale(1.2));
        return TARGETS.stream().noneMatch(target -> target.points < 0 && !target.down && target.box().clip(from, to).isPresent());
    }

    /** For a test: the middle of a live target of a kind that can be hit, in the world, or null. */
    public static Vec3 whereForTest(String kind) {
        return TARGETS.stream().filter(target -> target.kind.name().equals(kind) && !target.down && target.wait == 0).map(target -> target.box().getCenter()).findFirst().orElse(null);
    }

    /** For a test: how many of a kind are up. */
    public static int countForTest(String kind) {
        return (int) TARGETS.stream().filter(target -> target.kind.name().equals(kind) && !target.down).count();
    }

    /** For a test: what hitting everybody on the train is worth, the sum of whoever rides it now. */
    public static int ridersForTest() {
        return TARGETS.stream().filter(target -> target.car >= 0 && !target.down).mapToInt(target -> target.points).sum();
    }

    /** For a test: places in each round where a target's middle comes to stand, in the level's own numbers. */
    public static List<Vec3> sightsForTest(int which) {
        List<Vec3> sights = new ArrayList<>();
        if (which == 1) {
            for (int shelf = 0; shelf < 3; shelf++) for (double z : BOTTLES[shelf]) sights.add(new Vec3(Sets.SHELF + 0.5, F + 3.1 + shelf * 2, z));
            for (double z = FROM + 1; z <= FROM + SPAN - 1; z += 2) sights.add(new Vec3(Sets.BAR + 0.5, F + 2.9, z));
        } else if (which == 2) {
            // Somebody's chest behind each boulder, a rider's and a car on the train, and the tumbleweed at the top of a bounce.
            for (int z : Sets.ROCK_Z) sights.add(new Vec3(Sets.ROCKS + 1.0, F + 4.2, z + 1.0));
            for (double z = FROM; z <= FROM + SPAN; z += 2) {
                sights.add(new Vec3(Sets.TRESTLE + 0.6, RAIL_Y + 1.4, z));
                sights.add(new Vec3(Sets.TRESTLE + 0.35, RAIL_Y + 0.65, z));
                sights.add(new Vec3(Sets.ROCKS - 1.5, F + 2.6, z));
            }
        } else {
            for (int k = 0; k < 6; k++) sights.add(new Vec3(Sets.ROPE + 0.5, Sets.ROPE_Y - 0.6, 80.5 + k * 3.2));
            for (double z = FROM + 2; z <= FROM + SPAN - 2; z += 2) for (double[] part : PARTS) sights.add(new Vec3(BARKER_X - part[2], F + 1.3 + part[0], z + part[1]));
        }
        return sights;
    }

    /** Whether round 3 has been passed: the branch is done. */
    public static boolean champion() {
        return champion;
    }

    public static void wonForTest(ServerLevel level) {
        if (phase != Phase.IDLE) end(level);
        restore(3, true);
    }

    public static int openRound() {
        return open;
    }

    /** What a run that was saved and loaded had passed already. */
    public static void restore(int next, boolean won) {
        open = Math.max(1, Math.min(3, next));
        champion = won;
    }

    public static void forget() {
        if (host != null) host.discard();
        host = null;
        Sets.forget();
        TRAIN.clear();
        saidAt = -1;
        OFFERED.clear();
        phase = Phase.IDLE;
        SHOOTERS.clear();
        TARGETS.clear();
        barker = null;
        FOLDED.clear();
        AIMED.clear();
        open = 1;
        champion = false;
        met = false;
        java.util.Arrays.fill(QUALITY, 0);
        PURSES.clear();
        java.util.Arrays.fill(MISSED, 0);
        WINS.clear();
        BEST.clear();
    }

    // ---- He is the way in, as Odds-On is at the ranch (james, 2026-12-29: no starting by a button) ----

    /** Where The Barker keeps his booth between rounds: just behind the counter, in the middle, facing whoever comes in. */
    static final double HOST_X = Gallery.COUNTER + 2.8, HOST_Z = 88.5;
    private static TinEntity host;
    private static int hostClock, saidAt = -1;
    private static final Map<UUID, Integer> OFFERED = new HashMap<>();

    /**
     * Between rounds he stands behind the counter, and a right click talks to him: the first has him say what is next, the
     * second takes him up on it. For round 3 he goes to his stage.
     */
    public static void host(ServerLevel level, List<ServerPlayer> here, boolean wanted, java.util.function.Consumer<ServerPlayer> start) {
        if (phase != Phase.IDLE) return;
        hostClock++;
        // The stage shows what is shot next.
        if (!here.isEmpty()) Sets.show(level, openRound());
        boolean there = host != null && host.isAlive() && host.level() == level;
        if (!wanted || here.isEmpty()) {
            if (there) host.discard();
            host = null;
            return;
        }
        if (!there) {
            host = FrontierModule.TIN_MACHINE.get().create(level);
            if (host == null) return;
            Vec3 world = FrontierWalk.world(HOST_X, F + 1, HOST_Z);
            host.kind("barker").moveTo(world.x, world.y, world.z, 90, 0);
            host.setCustomName(Component.translatable("killclaude.frontier.barker"));
            host.setCustomNameVisible(true);
            host.talks(player -> talk(player, start));
            level.addFreshEntity(host);
        }
        if (hostClock % 20 == 0) for (ServerPlayer player : here) {
            Vec3 at = FrontierWalk.local(player.position());
            if (Math.hypot(at.x - HOST_X, at.z - HOST_Z) < 9 && !OFFERED.containsKey(player.getUUID())) player.displayClientMessage(Component.translatable("killclaude.frontier.host.hint.barker", Component.keybind("key.use")), true);
        }
        OFFERED.values().removeIf(since -> hostClock - since > Derby.OFFER);
        if (saidAt >= 0 && hostClock - saidAt > Derby.OFFER) hush();
    }

    private static void hush() {
        Boards.wipe("barker_says");
        saidAt = -1;
    }

    private static void talk(ServerPlayer player, java.util.function.Consumer<ServerPlayer> start) {
        if (phase != Phase.IDLE) return;
        if (OFFERED.remove(player.getUUID()) != null) {
            start.accept(player);
            return;
        }
        OFFERED.put(player.getUUID(), hostClock);
        if (host != null) host.act("attack_megaphone");
        player.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1, 1.2f);
        Boards.write(player.serverLevel(), "barker_says", new Vec3(HOST_X - 1.2, F + 3.1, HOST_Z - 2.4), 90, 0.75f, List.of(Component.translatable("killclaude.frontier.host.round." + openRound()).withStyle(ChatFormatting.YELLOW)), true);
        saidAt = hostClock;
        player.displayClientMessage(Component.translatable("killclaude.frontier.host.again.round", Component.keybind("key.use"), openRound()).withStyle(ChatFormatting.GOLD), true);
    }

    /** For a robot: a right click on him. */
    public static void talkForTest(ServerPlayer player) {
        if (host != null) host.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** Where shooters stand along the counter, the first in the middle of the stage. */
    public static final double[] STANDS = {88.5, 85.5, 91.5, 82.5};

    /** Everybody who is in The Frontier shoots, from behind the counter. */
    public static void start(ServerLevel level, int which, List<ServerPlayer> players) {
        start(level, which, players, true);
    }

    /** @param shown false for a test, which wants the sheet and the scores and nothing to look at */
    public static void start(ServerLevel level, int which, List<ServerPlayer> players, boolean shown) {
        if (phase != Phase.IDLE) end(level);
        show = shown;
        if (players.isEmpty()) return;
        if (show) Sets.show(level, which);
        // He leaves his booth: the range is the targets' now.
        if (host != null) host.discard();
        host = null;
        hush();
        OFFERED.clear();
        round = which;
        clock = 0;
        mark = (int) Math.round(MARK[round] * (1 - Math.min(EASIEST, EASIER * MISSED[round])) / 10) * 10;
        sheet = new Random(0xF5407L * round);
        SHOOTERS.clear();
        int place = 0;
        for (ServerPlayer player : players) {
            Shooter shooter = new Shooter(player);
            SHOOTERS.put(shooter.id, shooter);
            if (!show) continue;
            Vec3 at = FrontierWalk.world(Gallery.COUNTER - 1.5, F + 1, STANDS[place++ % STANDS.length]);
            player.stopRiding();
            player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), -90, 0);
            lend(player);
        }
        phase = Phase.COUNT;
        counts = COUNT;
        // The Barker rolls out while the count runs, the first time with a film, as a boss does.
        if (round == 3 && show) {
            rollOut(level);
            if (!met && barker != null) {
                met = true;
                counts = COUNT + Derby.FILM;
                barker.comesIn(com.killclaude.camera.Intro.of(barker).lead(), "spawn", 32);
                com.killclaude.camera.Films.enters(barker, players);
            }
        }
        board(level);
    }

    private static void rollOut(ServerLevel level) {
        barkerZ = 88.5;
        barker = tin(level, "barker", new Vec3(BARKER_X, F + 1, barkerZ), FrontierModule.TIN_MACHINE.get());
        if (barker != null && met) barker.act("spawn");
        moveBarker();
    }

    /** The gun is lent, into the hand. */
    /** Where what somebody held is kept while the Pea Shooter is in its place: with the player, so that it is saved with them. */
    private static final String KEPT = "killclaude_few_shot_kept";

    /**
     * The Pea Shooter into the hand, and what was there put by. It used to go to the first free slot, and with a full hotbar
     * and bag there was none: the weapon was gone (found by a robot, 0.2.1). Now it is kept with the player and comes back to
     * the same slot, whichever way the round ends for them: {@link #handBack}.
     */
    public static void lend(ServerPlayer player) {
        handBack(player);
        ItemStack gun = new ItemStack(FrontierModule.PEA_SHOOTER.get());
        GunItem.setMagazine(gun, GunItem.getMagazine(gun).with(LOADS));
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            CompoundTag kept = new CompoundTag();
            kept.putInt("slot", player.getInventory().selected);
            kept.put("item", held.save(player.registryAccess()));
            player.getPersistentData().put(KEPT, kept);
        }
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gun);
    }

    /** The gun goes, and what it stood in for is back where it was. Harmless for somebody who was lent nothing. */
    public static void handBack(ServerPlayer player) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(FrontierModule.PEA_SHOOTER.get()), -1, player.inventoryMenu.getCraftSlots());
        CompoundTag data = player.getPersistentData();
        if (!data.contains(KEPT)) return;
        CompoundTag kept = data.getCompound(KEPT);
        data.remove(KEPT);
        ItemStack own = ItemStack.parse(player.registryAccess(), kept.getCompound("item")).orElse(ItemStack.EMPTY);
        if (own.isEmpty()) return;
        int slot = kept.getInt("slot");
        var bag = player.getInventory();
        if (slot >= 0 && slot < 9 && bag.getItem(slot).isEmpty()) bag.setItem(slot, own);
        else if (!bag.add(own)) player.drop(own, false);
    }

    /**
     * Whoever has left the run, or the walk, has had their own things put back whole (ArenaSession). What was put by here
     * belonged to what they left, and must not come with them.
     */
    public static void leftBehind(ServerPlayer player) {
        player.getPersistentData().remove(KEPT);
        handBack(player);
    }

    /** Hears the Pea Shooter: when it may fire, where its shot went, and that loading it costs nothing. */
    public static void init() {
        // Whoever goes while the gun is lent has their own back first: before they are saved, and before what they carry falls.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) handBack(player);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getFrom() == KcIds.RUN && event.getEntity() instanceof ServerPlayer player && !ArenaSession.holdsRunState(player.level())) leftBehind(player);
        });
        // And whoever comes back after a game that stopped under them.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && !SHOOTERS.containsKey(player.getUUID())) handBack(player);
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) handBack(player);
        });
        NeoForge.EVENT_BUS.addListener((GunAboutToShootEvent event) -> {
            if (peaShooter(event.getShotProfile().itemStack()) && event.getEntity() instanceof ServerPlayer player && !mayFire(player)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((GunShootEvent.Pre event) -> {
            if (!peaShooter(event.getShotProfile().itemStack()) || !(event.getEntity() instanceof ServerPlayer player)) return;
            // Exactly where you aim, running or not.
            Vec3 way = aimOnce != null ? aimOnce : player.getLookAngle();
            aimOnce = null;
            event.setDirection(way.scale(Math.max(1.0e-3, event.getDirection().length())));
            shot(player.serverLevel(), player, player.getEyePosition(), way);
        });
        NeoForge.EVENT_BUS.addListener((AmmoEvent.Amount event) -> {
            if (peaShooter(event.getShotProfile().itemStack())) event.setAmmoToConsume(0);
        });
    }

    /** For a robot, whose head turns a moment after it is told to: where its next shot goes. */
    public static Vec3 aimOnce;

    private static boolean peaShooter(ItemStack stack) {
        return stack.is(FrontierModule.PEA_SHOOTER.get());
    }

    /** Outside a round it plinks at nothing. In one, only while it runs and while you have shots. */
    static boolean mayFire(ServerPlayer player) {
        Shooter shooter = SHOOTERS.get(player.getUUID());
        if (shooter == null) return phase == Phase.IDLE;
        return phase == Phase.ROUND && shooter.shots > 0;
    }

    /** One shot, along a line. Returns where it rang tin, in the world, or null for a miss. */
    public static Vec3 shot(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 way) {
        Shooter shooter = SHOOTERS.get(player.getUUID());
        if (shooter == null || phase != Phase.ROUND || shooter.shots <= 0) return null;
        shooter.shots--;
        Vec3 to = from.add(way.scale(RANGE));
        Target struck = null;
        Vec3 where = null;
        for (Target target : TARGETS) {
            if (target.down || target.wait > 0) continue;
            Vec3 hit = target.box().clip(from, to).orElse(null);
            if (hit != null && (where == null || hit.distanceToSqr(from) < where.distanceToSqr(from))) {
                struck = target;
                where = hit;
            }
        }
        if (struck == null) {
            shooter.streak = 0;
            player.playNotifySound(SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.PLAYERS, 0.6f, 0.6f);
            return null;
        }
        int points = struck.kind == Kind.DYNAMITE ? blast(level, struck) : struck.points;
        if (points == 0) {
            // Dynamite that caught nobody: a bang, and the streak is as it was.
            struck(level, struck);
            return where;
        }
        if (points < 0) {
            shooter.streak = 0;
            shooter.score += points;
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1, 1);
        } else {
            shooter.streak++;
            shooter.hits++;
            points *= times(shooter.streak);
            shooter.score += points;
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, Math.min(2, 0.8f + shooter.streak * 0.08f));
            level.sendParticles(ParticleTypes.WAX_OFF, where.x, where.y, where.z, 6, 0.2, 0.2, 0.2, 0.1);
        }
        say(level, where, points);
        struck(level, struck);
        return where;
    }

    /** The points, over the target, for a moment. */
    private static void say(ServerLevel level, Vec3 world, int points) {
        Display.TextDisplay text = show ? EntityType.TEXT_DISPLAY.create(level) : null;
        if (text == null) return;
        text.moveTo(world.x - 0.6, world.y + 0.6, world.z, 90, 0);
        CompoundTag tag = text.saveWithoutId(new CompoundTag());
        tag.putString("text", Component.Serializer.toJson(Component.literal((points > 0 ? "+" : "") + points).withStyle(points > 0 ? ChatFormatting.YELLOW : ChatFormatting.RED), level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putInt("background", 0);
        text.load(tag);
        level.addFreshEntity(text);
        SAID.put(text, 16);
    }

    private static final Map<Display.TextDisplay, Integer> SAID = new HashMap<>();

    /** The dynamite car: everybody still standing on the train goes down, for what they are worth, the townsfolk too. */
    private static int blast(ServerLevel level, Target dynamite) {
        int sum = 0;
        for (Target rider : List.copyOf(TARGETS)) {
            if (rider.car < 0 || rider.down) continue;
            sum += rider.points;
            fold(rider);
        }
        Vec3 at = dynamite.box().getCenter();
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 5, 0.2, 0.8, 1.6, 0);
        level.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2, 1.3f);
        return sum;
    }

    private static void struck(ServerLevel level, Target target) {
        if (target.kind == Kind.SHELF || target.kind == Kind.LANTERN || target.kind == Kind.GOLD) {
            level.playSound(null, net.minecraft.core.BlockPos.containing(target.box().getCenter()), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2, target.kind == Kind.GOLD ? 0.7f : 1.3f);
        }
        switch (target.kind) {
            case CAN -> {
                if (target.flying) fold(target);
                else {
                    if (target.look instanceof TinEntity tin) tin.act("hit");
                    // It flies off the fence, and a can in the air is worth three.
                    target.flying = true;
                    target.age = 0;
                    target.left = 24;
                    target.points = CAN_IN_AIR;
                }
            }
            case PART -> {
                AIMED.remove(target);
                if (barker != null) barker.act("hit_" + PART_NAMES[target.row]);
                fold(target);
                if (score() >= 1300 && ++sinceCabinet >= 4) {
                    sinceCabinet = 0;
                    // He turns round for three seconds, and his doors are open from 0.55 to 2.55 of them.
                    Target cabinet = add(level, new Target(Kind.CABINET, CABINET, 1.2, 1.56, new Vec3(BARKER_X - 0.78, F + 2.06, barkerZ)), null);
                    cabinet.wait = 11;
                    cabinet.left = 51;
                    if (barker != null) barker.act("cabinet_open");
                    level.playSound(null, net.minecraft.core.BlockPos.containing(FrontierWalk.world(BARKER_X, F + 3, barkerZ)), SoundEvents.CHEST_OPEN, SoundSource.HOSTILE, 2, 0.7f);
                }
            }
            default -> fold(target);
        }
    }

    /** Down it goes, and it lies there for half a second. */
    private static void fold(Target target) {
        target.down = true;
        unstrip(target);
        if (target.look instanceof TinEntity tin) {
            tin.act("hit");
            FOLDED.put(tin, 10);
        } else if (target.look != null) target.look.discard();
        target.look = null;
    }

    /** Gone at once, unhit: its time was up. */
    private static void away(Target target) {
        target.down = true;
        unstrip(target);
        if (target.look != null) target.look.discard();
        target.look = null;
    }

    /** The best score of anybody: the Barker's health, the other way round. */
    private static int score() {
        return SHOOTERS.values().stream().mapToInt(shooter -> shooter.score).max().orElse(0);
    }

    // ---- The clock ----------------------------------------------------------------------------------

    public static void tick(ServerLevel level, List<ServerPlayer> here) {
        SAID.entrySet().removeIf(entry -> {
            entry.getKey().setPos(entry.getKey().position().add(0, 0.04, 0));
            if (entry.setValue(entry.getValue() - 1) > 0) return false;
            entry.getKey().discard();
            return true;
        });
        FOLDED.entrySet().removeIf(entry -> {
            if (entry.setValue(entry.getValue() - 1) > 0) return false;
            entry.getKey().discard();
            return true;
        });
        Sets.tick(level);
        if (phase == Phase.IDLE) return;
        clock++;
        Map<UUID, ServerPlayer> present = new HashMap<>();
        for (ServerPlayer player : here) present.put(player.getUUID(), player);
        SHOOTERS.keySet().removeIf(id -> {
            if (present.containsKey(id)) return false;
            // Gone from the land but still in the game: the gun stays here.
            ServerPlayer gone = level.getServer().getPlayerList().getPlayer(id);
            if (gone != null && show) handBack(gone);
            return true;
        });
        if (SHOOTERS.isEmpty()) {
            end(level);
            return;
        }
        // Whoever is still shooting and has no gun gets one again: a death that the run undid took it, or they dropped it.
        if (show && phase != Phase.OVER && clock % 20 == 0) for (Shooter shooter : SHOOTERS.values()) {
            ServerPlayer player = present.get(shooter.id);
            if (player.isAlive() && player.getInventory().countItem(FrontierModule.PEA_SHOOTER.get()) == 0) lend(player);
        }
        if (phase == Phase.COUNT) {
            int left = counts - clock;
            if (show && left % 20 == 0 && left > 0 && left <= 60) for (Shooter shooter : SHOOTERS.values()) {
                Boards.title(present.get(shooter.id), Component.literal(String.valueOf(left / 20)), Component.translatable("killclaude.frontier.few_shot.round." + round, mark), 18);
                present.get(shooter.id).playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1, 1);
            }
            if (left > 0) return;
            phase = Phase.ROUND;
            clock = 0;
            setUp(level);
            level.playSound(null, net.minecraft.core.BlockPos.containing(FrontierWalk.world(Gallery.COUNTER, F + 2, 88)), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, 1.2f);
            return;
        }
        if (phase == Phase.OVER) {
            if (clock > AFTER) end(level);
            return;
        }
        switch (round) {
            case 1 -> theBackBar(level);
            case 2 -> theRailLine(level);
            default -> theBarker(level, present);
        }
        move(level);
        for (Shooter shooter : SHOOTERS.values()) {
            // An empty gun is full again after its 0.8 s, whatever the pack holds.
            ItemStack held = present.get(shooter.id).getMainHandItem();
            if (peaShooter(held) && GunItem.getMagazine(held).isEmpty()) {
                if (++shooter.loading >= RELOAD_TICKS) {
                    GunItem.setMagazine(held, GunItem.getMagazine(held).with(LOADS));
                    shooter.loading = 0;
                }
            } else shooter.loading = 0;
            if (show && clock % 4 == 0) present.get(shooter.id).displayClientMessage(hud(shooter), true);
        }
        if (clock % 10 == 0) board(level);
        boolean spent = SHOOTERS.values().stream().allMatch(shooter -> shooter.shots <= 0);
        // The bell rings when the shots are gone or the time is up, and in the last round as soon as the Barker has had enough.
        if (spent || clock >= LASTS[round] || round == 3 && score() >= mark) finish(level, present);
    }

    /** Your own score, the mark, your streak and your shots, and in a party everybody else's score beside it, the best first. */
    static Component hud(Shooter shooter) {
        net.minecraft.network.chat.MutableComponent line = Component.translatable("killclaude.frontier.few_shot.hud", shooter.score, mark, times(shooter.streak + 1), shooter.shots);
        List<Shooter> order = new ArrayList<>(SHOOTERS.values());
        order.sort(Comparator.comparingInt(other -> -other.score));
        for (Shooter other : order) {
            if (other == shooter) continue;
            line.append(Component.translatable("killclaude.frontier.rival", other.name, other.score).withStyle(other.score > shooter.score ? ChatFormatting.RED : ChatFormatting.GREEN));
        }
        return line;
    }

    /** For a test: what somebody's own screen says, as plain words. */
    public static String hudOf(ServerPlayer player) {
        Shooter shooter = SHOOTERS.get(player.getUUID());
        return shooter == null ? "" : hud(shooter).getString();
    }

    /** For a test: the board's lines, as plain words. */
    public static List<String> boardLines() {
        return lines().stream().map(Component::getString).toList();
    }

    /** @param kind the tin it is made of, or null for a box with nothing of its own to see, such as a part of the Barker */
    private static Target add(ServerLevel level, Target target, String kind) {
        if (kind != null) target.look = tin(level, kind, target.at, FrontierModule.TIN.get());
        if (target.look instanceof TinEntity tin && !kind.equals("target_bottle")) tin.act("up");
        TARGETS.add(target);
        return target;
    }

    /** Somebody behind a rock, with the bar of their colour under their feet. */
    private static Target standing(ServerLevel level, Target target) {
        Display strip = show ? EntityType.BLOCK_DISPLAY.create(level) : null;
        if (strip == null) return target;
        Vec3 world = FrontierWalk.world(target.at.x - 0.2, target.at.y - 0.05, target.at.z);
        strip.moveTo(world.x, world.y, world.z, 0, 0);
        CompoundTag tag = strip.saveWithoutId(new CompoundTag());
        tag.put("block_state", NbtUtils.writeBlockState((target.kind == Kind.BANDIT ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState()));
        shape(tag, floats(-0.1f, 0, -0.7f), floats(0.2f, 0.3f, 1.4f));
        strip.load(tag);
        level.addFreshEntity(strip);
        target.strip = strip;
        return target;
    }

    private static void unstrip(Target target) {
        if (target.strip != null) target.strip.discard();
        target.strip = null;
    }

    /** A target that is shown as a block or a cutout. */
    private static Target add(Target target, Entity prop) {
        target.look = prop;
        TARGETS.add(target);
        return target;
    }

    /** One of Minecraft's own items as a flat piece of tin, facing the counter, its middle at the given place. */
    private static Entity cutout(ServerLevel level, Vec3 middle, net.minecraft.world.item.Item item, float size) {
        return prop(level, middle, EntityType.ITEM_DISPLAY, size, false, tag -> tag.put("item", new ItemStack(item).save(level.registryAccess())));
    }

    /** A block as it is, standing on the given place. */
    private static Entity block(ServerLevel level, Vec3 foot, net.minecraft.world.level.block.state.BlockState state, float size) {
        return prop(level, foot, EntityType.BLOCK_DISPLAY, size, true, tag -> tag.put("block_state", NbtUtils.writeBlockState(state)));
    }

    private static Entity prop(ServerLevel level, Vec3 at, EntityType<? extends Display> type, float size, boolean corner, java.util.function.Consumer<CompoundTag> what) {
        Display prop = show ? type.create(level) : null;
        if (prop == null) return null;
        Vec3 world = FrontierWalk.world(at.x, at.y, at.z);
        prop.moveTo(world.x, world.y, world.z, 90, 0);
        CompoundTag tag = prop.saveWithoutId(new CompoundTag());
        what.accept(tag);
        shape(tag, floats(corner ? -size / 2 : 0, 0, corner ? -size / 2 : 0), floats(size, size, size));
        prop.load(tag);
        level.addFreshEntity(prop);
        return prop;
    }

    /** How a display is stretched and shifted, and how it is lit. */
    private static void shape(CompoundTag tag, ListTag shift, ListTag scale) {
        CompoundTag shape = new CompoundTag();
        shape.put("translation", shift);
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("scale", scale);
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        // It glides from where it was to where it is, and is as bright as tin in a lit hall whatever the set.
        tag.putInt("teleport_duration", 2);
        CompoundTag bright = new CompoundTag();
        bright.putInt("sky", 15);
        bright.putInt("block", 15);
        tag.put("brightness", bright);
        tag.putFloat("view_range", 3);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    /** Everything in the hall looks back at the counter, which is west. */
    private static TinEntity tin(ServerLevel level, String kind, Vec3 at, net.minecraft.world.entity.EntityType<TinEntity> type) {
        TinEntity tin = show ? type.create(level) : null;
        if (tin == null) return null;
        Vec3 world = FrontierWalk.world(at.x, at.y, at.z);
        tin.kind(kind).moveTo(world.x, world.y, world.z, 90, 0);
        level.addFreshEntity(tin);
        return tin;
    }

    /** Everything that stands for the whole round. */
    private static void setUp(ServerLevel level) {
        // The Barker rolled out during the count, and stays.
        TinEntity out = round == 3 ? barker : null;
        if (out != null) barker = null;
        clear();
        barker = out;
        if (round == 1) {
            bottles(level);
        } else if (round == 2) {
            trains = 0;
        } else if (round == 3) {
            barkerZ = 88.5;
            barkerWay = 1;
            sinceCabinet = 0;
            nextAttack = 30;
            if (barker == null) rollOut(level);
            // Six lanterns on the camp's rope: small, worth little, and they keep a streak alive between his targets.
            for (int k = 0; k < 6; k++) {
                Vec3 at = new Vec3(Sets.ROPE + 0.5, Sets.ROPE_Y - 1.2, 80.5 + k * 3.2);
                Target lantern = add(new Target(Kind.LANTERN, LANTERN, 0.9, 1.2, at),
                        block(level, at, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING, true), 2f));
                lantern.row = k;
                lantern.along = at.z;
            }
        }
    }

    /** Across the stage, between the curtains. */
    private static final double FROM = Gallery.Z0 + 3, SPAN = Gallery.Z1 - Gallery.Z0 - 6;

    // ---- Round 1: the back bar. Bottles that stand still, cans that slide, and a golden bottle thrown twice -----

    /** Where the bottles stand on each shelf, clear of its posts. */
    private static final double[][] BOTTLES = {{80.2, 84.5, 86.5, 88.5, 90.5, 92.5, 96.8}, {80.8, 85.5, 87.5, 89.5, 91.5, 96.2}, {84.0, 87.0, 90.0, 93.0}};
    static final double MUG_SPEED = 0.17;

    /** The barkeep stocks the shelves again: every bottle is back. */
    private static void bottles(ServerLevel level) {
        TARGETS.removeIf(target -> {
            if (target.kind != Kind.SHELF) return false;
            if (target.look != null) target.look.discard();
            return true;
        });
        for (int shelf = 0; shelf < 3; shelf++) for (double z : BOTTLES[shelf]) {
            add(level, new Target(Kind.SHELF, SHELF[shelf], 0.65, 1.3, new Vec3(Sets.SHELF + 0.5, F + 2.5 + shelf * 2, z)), "target_bottle").row = shelf;
        }
    }

    private static void theBackBar(ServerLevel level) {
        if (clock % 300 == 0) bottles(level);
        // A can down the bar, from one end and then the other. Hit, it jumps, and in the air it is worth three.
        if (clock % 45 == 10) {
            int way = clock / 45 % 2 == 0 ? 1 : -1;
            add(level, new Target(Kind.CAN, CAN, 0.7, 1.05, new Vec3(Sets.BAR + 0.5, F + 2.5, way > 0 ? FROM : FROM + SPAN)), "target_can").row = way;
        }
        // The golden bottle, thrown over the bar, once from each side.
        if (clock == 20 * 14 || clock == 20 * 34) {
            Vec3 at = new Vec3(Sets.BAR + 3.5, F + 3, FROM);
            Target gold = add(new Target(Kind.GOLD, GOLD, 0.8, 1.0, at), cutout(level, at.add(0, 0.5, 0), Items.HONEY_BOTTLE, 1.5f));
            gold.lookY = 0.5;
            gold.left = 40;
            gold.row = clock == 20 * 14 ? 1 : -1;
        }
        for (Target target : List.copyOf(TARGETS)) {
            if (target.kind == Kind.CAN && !target.flying) {
                target.at = target.at.add(0, 0, target.row * MUG_SPEED);
                if (target.at.z < FROM || target.at.z > FROM + SPAN) away(target);
            }
            if (target.kind == Kind.GOLD) toss(target, 40, 4.5);
        }
    }

    /** Thrown from one side to the other in so many ticks, so high. */
    private static void toss(Target target, int ticks, double high) {
        double t = Math.min(1, ++target.age / (double) ticks), across = target.row > 0 ? t : 1 - t;
        target.at = new Vec3(target.at.x, F + 3 + 4 * high * t * (1 - t), FROM + SPAN * across);
    }

    // ---- Round 2: the rail line. A train with riders, somebody behind every rock, and tumbleweed -------------------

    /** One car of the train: what it is, the cutout that is seen, and what can be hit on it. */
    private static final class Car {
        /** What it is built of, to look at, and each piece's place before the rail's middle. */
        final List<Entity> parts = new ArrayList<>();
        /** Null for none, else the tin that rides it; or DYNAMITE and STRONGBOX, which are the car itself. */
        final Kind rides;
        Target target;
        boolean out, gone;

        Car(Kind rides) {
            this.rides = rides;
        }
    }

    private static final List<Car> TRAIN = new ArrayList<>();
    private static double trainHead;
    private static int trainWay, trains;
    static final double TRAIN_SPEED = 0.15, CAR = 2.4, RAIL_Y = F + 6.1;
    /** The rails run wall to wall, and a car is there from one wall to the other. */
    private static final double RAIL_FROM = Gallery.Z0 + 1.6, RAIL_TO = Gallery.Z1 - 0.6;
    /** A place on each rock, and how long it is taken. */
    private static final int[] BUSY = new int[Sets.ROCK_Z.length];

    private static void theRailLine(ServerLevel level) {
        if (TRAIN.isEmpty() && clock % 20 == 10) depart();
        roll(level);
        for (int i = 0; i < BUSY.length; i++) if (BUSY[i] > 0) BUSY[i]--;
        // Somebody comes up behind a rock for a little over a second.
        if (clock % 16 == 1) {
            int slot = sheet.nextInt(BUSY.length);
            double roll = sheet.nextDouble();
            if (BUSY[slot] == 0) {
                Vec3 at = new Vec3(Sets.ROCKS + 1.0, F + 3, Sets.ROCK_Z[slot] + 1.0);
                if (roll < 0.6) {
                    standing(level, add(level, new Target(Kind.BANDIT, BANDIT, 1.2, 1.9, at), "target_bandit")).left = 26;
                    BUSY[slot] = 32;
                } else if (roll < 0.8) {
                    standing(level, add(level, new Target(Kind.TOWNSFOLK, TOWNSFOLK, 1.25, 1.8, at), "target_townsfolk")).left = 26;
                    BUSY[slot] = 32;
                } else {
                    // One of the townsfolk, and a bandit behind who stays when they go: 80, if you wait.
                    standing(level, add(level, new Target(Kind.TOWNSFOLK, TOWNSFOLK, 1.25, 1.8, at.add(-0.4, 0, 0)), "target_townsfolk")).left = 24;
                    standing(level, add(level, new Target(Kind.BANDIT, BANDIT_BEHIND, 1.2, 1.9, at), "target_bandit")).left = 42;
                    BUSY[slot] = 48;
                }
            }
        }
        // Tumbleweed, bouncing across in front of the rocks.
        if (clock % 90 == 45) {
            Vec3 at = new Vec3(Sets.ROCKS - 1.5, F + 1, FROM);
            Target weed = add(new Target(Kind.WEED, WEED, 1.1, 1.1, at), block(level, at, Blocks.DEAD_BUSH.defaultBlockState(), 1.5f));
            weed.left = 56;
            weed.row = sheet.nextBoolean() ? 1 : -1;
        }
        for (Target target : TARGETS) {
            if (target.kind != Kind.WEED) continue;
            double t = ++target.age / 56.0, across = target.row > 0 ? t : 1 - t;
            target.at = new Vec3(target.at.x, F + 1 + Math.abs(Math.sin(t * Math.PI * 3)) * 1.8, FROM + SPAN * across);
        }
    }

    /**
     * A train leaves: an engine, four cars with somebody in each, and behind them every second time a car of dynamite and the
     * third time the strongbox. Who rides is the sheet's.
     */
    private static void depart() {
        trains++;
        trainWay = trains % 2 == 1 ? 1 : -1;
        trainHead = trainWay > 0 ? RAIL_FROM : RAIL_TO;
        TRAIN.add(new Car(null));
        for (int k = 0; k < 4; k++) TRAIN.add(new Car(sheet.nextDouble() < 0.3 ? Kind.TOWNSFOLK : Kind.BANDIT));
        if (trains % 2 == 0) TRAIN.add(new Car(Kind.DYNAMITE));
        else if (trains == 3) TRAIN.add(new Car(Kind.STRONGBOX));
    }

    /** A car of blocks on two pairs of wheels: the engine black with its stack, a passenger car in wood, dynamite, gold. */
    private static void build(ServerLevel level, Car car, int place) {
        double z = trainHead - trainWay * place * CAR;
        for (double wheel : new double[] {-0.6, 0.6}) piece(level, car, z, wheel, 0, 0.7f, 0.35f, 0.45f, Blocks.BLACK_CONCRETE);
        if (place == 0) {
            piece(level, car, z, 0, 0.3, 0.7f, 0.8f, 2.1f, Blocks.BLACKSTONE);
            piece(level, car, z, trainWay * 0.6, 1.1, 0.4f, 0.8f, 0.4f, Blocks.BLACK_CONCRETE);
            piece(level, car, z, -trainWay * 0.6, 1.1, 0.7f, 0.7f, 0.8f, Blocks.RED_TERRACOTTA);
        } else if (car.rides == Kind.DYNAMITE) piece(level, car, z, 0, 0.3, 0.7f, 1.05f, 1.8f, Blocks.TNT);
        else if (car.rides == Kind.STRONGBOX) piece(level, car, z, 0, 0.3, 0.7f, 0.95f, 1.5f, Blocks.GOLD_BLOCK);
        // Red for a car with a bandit in it, white for one of the townsfolk: who to shoot is read from the car.
        else piece(level, car, z, 0, 0.3, 0.6f, 0.75f, 2.1f, car.rides == Kind.TOWNSFOLK ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
    }

    /** One block of a car, stretched: {@code along} from the car's middle, {@code up} from the rail. */
    private static void piece(ServerLevel level, Car car, double z, double along, double up, float deep, float high, float wide, net.minecraft.world.level.block.Block block) {
        Display piece = show ? EntityType.BLOCK_DISPLAY.create(level) : null;
        if (piece == null) return;
        Vec3 world = FrontierWalk.world(Sets.TRESTLE + 0.35, RAIL_Y + 0.05 + up, z);
        piece.moveTo(world.x, world.y, world.z, 0, 0);
        CompoundTag tag = piece.saveWithoutId(new CompoundTag());
        tag.put("block_state", NbtUtils.writeBlockState(block.defaultBlockState()));
        shape(tag, floats(-deep / 2, 0, (float) along - wide / 2), floats(deep, high, wide));
        piece.load(tag);
        level.addFreshEntity(piece);
        car.parts.add(piece);
    }

    private static void roll(ServerLevel level) {
        if (TRAIN.isEmpty()) return;
        trainHead += trainWay * TRAIN_SPEED;
        boolean left = true;
        int worth = 0;
        Target dynamite = null;
        for (int i = 0; i < TRAIN.size(); i++) {
            Car car = TRAIN.get(i);
            double z = trainHead - trainWay * i * CAR;
            boolean in = z >= RAIL_FROM && z <= RAIL_TO;
            if (!car.gone) left = false;
            if (in && !car.out) {
                car.out = true;
                boolean itself = car.rides == Kind.DYNAMITE || car.rides == Kind.STRONGBOX;
                build(level, car, i);
                if (itself) {
                    car.target = new Target(car.rides, car.rides == Kind.STRONGBOX ? STRONGBOX : 0, 1.5, 1.3, new Vec3(Sets.TRESTLE + 0.35, RAIL_Y + 0.2, z));
                    TARGETS.add(car.target);
                } else if (car.rides != null) {
                    boolean bandit = car.rides == Kind.BANDIT;
                    car.target = add(level, new Target(car.rides, bandit ? BANDIT : TOWNSFOLK, bandit ? 1.2 : 1.25, bandit ? 1.9 : 1.8, new Vec3(Sets.TRESTLE - 0.05, RAIL_Y + 0.85, z)), bandit ? "target_bandit" : "target_townsfolk");
                    car.target.car = i;
                }
            }
            if (!in && car.out && !car.gone) {
                car.gone = true;
                car.parts.forEach(Entity::discard);
                car.parts.clear();
                if (car.target != null && !car.target.down) away(car.target);
            }
            if (!in || car.gone) continue;
            for (Entity part : car.parts) part.setPos(part.getX(), part.getY(), FrontierWalk.world(0, 0, z).z);
            if (i == 0 && show && clock % 3 == 0) {
                Vec3 stack = FrontierWalk.world(Sets.TRESTLE + 0.35, RAIL_Y + 2.1, z + trainWay * 0.6);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, stack.x, stack.y, stack.z, 1, 0.05, 0.1, 0.05, 0.01);
            }
            if (car.target == null || car.target.down) continue;
            car.target.at = new Vec3(car.target.at.x, car.target.at.y, z);
            if (car.target.kind == Kind.DYNAMITE) dynamite = car.target;
            else if (car.target.car >= 0) worth += car.target.points;
        }
        // What the dynamite would make now, for whoever looks before they shoot: never less than nothing.
        if (dynamite != null) dynamite.points = Math.max(0, worth);
        if (left) TRAIN.clear();
    }

    // ---- Round 3: the Barker --------------------------------------------------------------------------

    static final double BARKER_X = 34.5;
    /**
     * Hat, megaphone, left hand, right hand. Each is warned of for a second, stands from 0.3 of it, and a cork flies at its end.
     * Measured in the game where the model draws them while they stand (TinRenderer, KC_TIN_MEASURE): {foot of the target above his feet, across, towards the counter}.
     * He holds both hands out in front of him, side by side, and the megaphone over them.
     */
    private static final double[][] PARTS = {{3.78, 0, -0.35}, {2.79, 0.17, 1.5}, {2.13, 0.32, 1.64}, {2.13, -0.32, 1.64}};

    /** A spark in the middle of every box that can be hit now, for a picture that shows whether box and tin agree. */
    public static void markForTest(ServerLevel level) {
        for (Target target : TARGETS) {
            if (target.down || target.wait > 0) continue;
            Vec3 at = target.box().getCenter();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x - 0.3, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    private static Vec3 part(int which) {
        return new Vec3(BARKER_X - PARTS[which][2], F + 1 + PARTS[which][0], barkerZ + PARTS[which][1]);
    }
    private static final String[] PART_NAMES = {"hat", "megaphone", "left_hand", "right_hand"};

    private static void theBarker(ServerLevel level, Map<UUID, ServerPlayer> present) {
        int best = score();
        // From 700 he rolls along his rail.
        if (best >= 700) {
            barkerZ += barkerWay * 0.12;
            if (barkerZ > FROM + SPAN - 2 || barkerZ < FROM + 2) barkerWay = -barkerWay;
        }
        moveBarker();
        if (barker != null) barker.loop(best >= 700 ? "move" : "idle");
        // The lanterns sway on their rope.
        for (Target target : TARGETS) if (target.kind == Kind.LANTERN) target.at = new Vec3(target.at.x, target.at.y, target.along + 0.35 * Math.sin((clock + target.row * 17) / 9.0));
        for (Target target : TARGETS) {
            if (target.kind == Kind.PART) target.at = part(target.row).add(0, -0.075, 0);
            if (target.kind == Kind.CABINET) target.at = new Vec3(BARKER_X - 0.78, F + 2.06, barkerZ);
        }
        // A cork from every target that was left standing for its second.
        AIMED.entrySet().removeIf(entry -> {
            Target target = entry.getKey();
            ServerPlayer player = present.get(entry.getValue());
            if (target.down) return true;
            if (player != null && clock % 2 == 0) line(level, target.box().getCenter(), player.getEyePosition().add(0, -0.3, 0));
            if (target.left > 1) return false;
            if (barker != null) barker.act("attack_" + PART_NAMES[target.row]);
            if (player != null) {
                player.hurt(level.damageSources().generic(), CORK);
                level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.HOSTILE, 1.5f, 1.6f);
            }
            return true;
        });
        if (--nextAttack > 0) return;
        nextAttack = best >= 1300 ? 26 : best >= 700 ? 30 : 34;
        // One target at a time, two from 1,000, and one more for each player after the first.
        int many = (best >= 700 ? 2 : 1) + SHOOTERS.size() - 1;
        List<Shooter> who = new ArrayList<>(SHOOTERS.values());
        for (int i = 0; i < many; i++) {
            int part = sheet.nextInt(PARTS.length);
            if (TARGETS.stream().anyMatch(target -> target.kind == Kind.PART && !target.down && target.row == part)) continue;
            // A little wider than the tin, and up from a fifth of its second of warning: it rolls while you aim.
            Target target = add(level, new Target(Kind.PART, PART, 0.75, 0.75, part(part).add(0, -0.075, 0)), null);
            target.row = part;
            target.wait = 4;
            target.left = 20;
            if (barker != null) barker.act("telegraph_" + PART_NAMES[part]);
            AIMED.put(target, who.get((clock / 7 + i) % who.size()).id);
        }
    }

    private static void moveBarker() {
        if (barker != null) barker.setPos(FrontierWalk.world(BARKER_X, F + 1, barkerZ));
    }

    /** The white line of a warning. */
    private static void line(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        // Dots, and none in the last blocks before the face they are meant for.
        int steps = (int) (way.length() / 1.2);
        for (int i = 1; i < steps - 4; i++) {
            Vec3 at = from.add(way.scale(i / (double) steps));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    // ---- Everything that moves, and the end ------------------------------------------------------------

    private static void move(ServerLevel level) {
        for (Target target : List.copyOf(TARGETS)) {
            if (target.down) {
                TARGETS.remove(target);
                continue;
            }
            if (target.kind == Kind.CAN && target.flying) target.at = target.at.add(0.05, 0.28 - ++target.age * 0.022, 0);
            if (target.wait > 0) target.wait--;
            if (target.left > 0 && --target.left == 0) {
                away(target);
                continue;
            }
            if (target.look != null) {
                Vec3 world = FrontierWalk.world(target.at.x, target.at.y + target.lookY, target.at.z);
                target.look.setPos(world);
            }
        }
    }

    /** The board over the arch, between the bulbs: the mark, the time, and everybody's score in order. */
    private static void board(ServerLevel level) {
        if (!show) return;
        List<Component> lines = new ArrayList<>(lines());
        // The best anybody here has ever shot it, from their profile.
        List<ServerPlayer> here = SHOOTERS.keySet().stream().map(id -> level.getServer().getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).toList();
        Object[] ever = GameRecords.bestOf(here, GameRecords.round(round));
        if (ever != null) lines.add(Component.translatable("killclaude.frontier.record.ever", ever[0], ever[1]).withStyle(ChatFormatting.LIGHT_PURPLE));
        Boards.write(level, "few_shot", new Vec3(Gallery.ARCH - 0.1, F + 10.15, 88.5), 90, 2f, lines);
    }

    private static List<Component> lines() {
        List<Component> lines = new ArrayList<>();
        int left = phase == Phase.ROUND ? Math.max(0, LASTS[round] - clock) : LASTS[round];
        lines.add(Component.translatable("killclaude.frontier.few_shot.board", round, mark, Boards.time(left)).withStyle(ChatFormatting.BOLD));
        List<Shooter> order = new ArrayList<>(SHOOTERS.values());
        order.sort(Comparator.comparingInt(shooter -> -shooter.score));
        for (Shooter shooter : order) {
            lines.add(Component.literal(shooter.name + "  ").withStyle(ChatFormatting.YELLOW).append(Component.literal(String.valueOf(shooter.score)).withStyle(shooter.score >= mark ? ChatFormatting.GREEN : ChatFormatting.WHITE))
                    .append(Component.translatable("killclaude.frontier.few_shot.shots", shooter.shots).withStyle(ChatFormatting.GRAY)));
        }
        Integer best = BEST.getOrDefault(round, Map.of()).values().stream().max(Integer::compare).orElse(null);
        if (best != null) lines.add(Component.translatable("killclaude.frontier.record", best).withStyle(ChatFormatting.AQUA));
        return lines;
    }

    private static void finish(ServerLevel level, Map<UUID, ServerPlayer> present) {
        Shooter winner = SHOOTERS.values().stream().max(Comparator.comparingInt(shooter -> shooter.score)).orElseThrow();
        boolean passed = winner.score >= mark;
        lastPassed = passed;
        phase = Phase.OVER;
        clock = 0;
        if (passed) {
            // How well it went, for the pay (README §5): 1 at the round's own mark, 1.5 at half as much again.
            QUALITY[round] = Math.max(1, Math.min(1.5, winner.score / (double) MARK[round]));
            if (SHOOTERS.size() > 1) PURSES.add(winner.id);
            if (round == 3) champion = true;
            WINS.merge(winner.name, 1, Integer::sum);
            open = Math.max(open, Math.min(3, round + 1));
            MISSED[round] = 0;
        } else MISSED[round]++;
        clear();
        level.playSound(null, net.minecraft.core.BlockPos.containing(FrontierWalk.world(Gallery.COUNTER, F + 2, 88)), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2, passed ? 1.4f : 0.7f);
        for (Shooter shooter : SHOOTERS.values()) {
            BEST.computeIfAbsent(round, k -> new HashMap<>()).merge(shooter.name, shooter.score, Math::max);
            ServerPlayer player = present.get(shooter.id);
            if (show && shooter.score > 0) GameRecords.made(player, GameRecords.round(round), shooter.score);
            int next = (int) Math.round(MARK[round] * (1 - Math.min(EASIEST, EASIER * MISSED[round])) / 10) * 10;
            Component small = passed ? Component.translatable("killclaude.frontier.few_shot.won_by", winner.name, winner.score) : Component.translatable("killclaude.frontier.few_shot.again", next);
            if (!show) continue;
            Boards.title(player, Component.translatable(passed ? "killclaude.frontier.few_shot.passed" : "killclaude.frontier.few_shot.missed").withStyle(passed ? ChatFormatting.GOLD : ChatFormatting.RED), small, 70);
            for (Shooter each : SHOOTERS.values()) player.sendSystemMessage(Component.translatable("killclaude.frontier.few_shot.line", each.name, each.score, each.hits, SHOTS - each.shots));
        }
        board(level);
    }

    private static void clear() {
        for (Target target : TARGETS) {
            if (target.look != null) target.look.discard();
            unstrip(target);
        }
        TARGETS.clear();
        if (barker != null) barker.discard();
        barker = null;
        AIMED.clear();
        for (Car car : TRAIN) car.parts.forEach(Entity::discard);
        TRAIN.clear();
        java.util.Arrays.fill(BUSY, 0);
    }

    /** The gun goes back over the counter. */
    private static void end(ServerLevel level) {
        clear();
        for (UUID id : SHOOTERS.keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && show) handBack(player);
        }
        SHOOTERS.clear();
        phase = Phase.IDLE;
    }
}
