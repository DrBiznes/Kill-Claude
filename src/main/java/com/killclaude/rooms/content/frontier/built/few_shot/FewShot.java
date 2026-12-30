package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.rooms.content.frontier.Boards;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Few-Shot, the shooting gallery (README §5a): three rounds of thirty shots, a mark to beat in each, one small gun for
 * everybody. Everybody shoots at once at the same targets, and a target is hit for whoever was first. A round is passed when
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
    static final int[] MARK = {0, 1200, 2000, 3000}, LASTS = {0, 20 * 60, 20 * 60, 20 * 100};
    /**
     * A round missed lowers its mark by this much, down to half. The README said down to 75%, but worked out shot by shot somebody
     * who hits seven in ten passes the Barker's 2,250 only one try in three, and at six in ten almost never: nobody may be stuck
     * at a wool for good, so it goes on down.
     */
    static final double EASIER = 0.05, EASIEST = 0.5;
    static final int CAN = 10, CAN_IN_AIR = 30, GOLD = 150, BANDIT = 40, BANDIT_BEHIND = 80, BOTTLE = 60, TOWNSFOLK = -100, PART = 60, CABINET = 300;
    static final int[] DUCK = {20, 30, 50};
    /** A cork: what it costs to let the Barker's target stand. */
    static final float CORK = 3;
    static final int COUNT = 60, AFTER = 80;
    private static final int F = Frontier.FLOOR;

    /** Hits in a row: twice from the third, three times from the sixth, four times from the tenth. */
    public static int times(int streak) {
        return streak >= 10 ? 4 : streak >= 6 ? 3 : streak >= 3 ? 2 : 1;
    }

    public enum Phase { IDLE, COUNT, ROUND, OVER }

    private enum Kind { CAN, DUCK, GOLD, BANDIT, TOWNSFOLK, BOTTLE, PART, CABINET }

    /** Something to shoot at: where it is now, how big, what it is worth, and the block that shows it. */
    private static final class Target {
        final Kind kind;
        int points;
        final double wide, high;
        Vec3 at;
        /** Ticks it still stands, or -1 for as long as the round. */
        int left = -1;
        /** A row of ducks: which, and how far along. A bottle: its age. */
        int row, age;
        double along;
        boolean flying, down;
        TinEntity look;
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
    private static final Map<TinEntity, Integer> FOLDED = new HashMap<>();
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

    /** Everybody who is in The Frontier shoots, from behind the counter. */
    public static void start(ServerLevel level, int which, List<ServerPlayer> players) {
        start(level, which, players, true);
    }

    /** @param shown false for a test, which wants the sheet and the scores and nothing to look at */
    public static void start(ServerLevel level, int which, List<ServerPlayer> players, boolean shown) {
        if (phase != Phase.IDLE) end(level);
        show = shown;
        if (players.isEmpty()) return;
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
            Vec3 at = FrontierWalk.world(Gallery.COUNTER - 1.5, F + 1, Gallery.Z0 + 4.5 + place++ % 4 * 4.5);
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

    /** Hears the Pea Shooter: when it may fire, where its shot went, and that loading it costs nothing. */
    public static void init() {
        // Whoever goes while the gun is lent has their own back first: before they are saved, and before what they carry falls.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) handBack(player);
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
        int points = struck.points;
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

    private static void struck(ServerLevel level, Target target) {
        switch (target.kind) {
            case CAN -> {
                if (target.flying) fold(target);
                else {
                    if (target.look != null) target.look.act("hit");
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
                if (score() >= 2000 && ++sinceCabinet >= 4) {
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
        if (target.look != null) {
            target.look.act("hit");
            FOLDED.put(target.look, 10);
        }
        target.look = null;
    }

    /** Gone at once, unhit: its time was up. */
    private static void away(Target target) {
        target.down = true;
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
            case 1 -> cansAndDucks(level);
            case 2 -> theStreet(level);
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
        if (target.look != null && !kind.equals("target_bottle")) target.look.act("up");
        TARGETS.add(target);
        return target;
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
            cans(level);
            for (int row = 0; row < 3; row++) for (int k = 0; k < 4; k++) {
                Target duck = add(level, new Target(Kind.DUCK, DUCK[row], 1.25, 1.0, new Vec3(ROW_X[row], ROW_Y[row], FROM + k * SPAN / 4)), "target_duck");
                duck.row = row;
                duck.along = k * SPAN / 4;
            }
        } else if (round == 3) {
            barkerZ = 88.5;
            barkerWay = 1;
            sinceCabinet = 0;
            nextAttack = 30;
            if (barker == null) rollOut(level);
        }
    }

    // ---- Round 1: cans on a fence, and three rows of ducks going opposite ways ---------------------

    private static final double[] ROW_X = {44.5, 50.5, 56.5}, ROW_Y = {F + 2.2, F + 3.9, F + 5.6}, ROW_SPEED = {0.15, -0.22, 0.3};
    /** The rows run the width of the hall, and a duck that leaves at one side comes in at the other. */
    private static final double FROM = Gallery.Z0 + 1.5, SPAN = Gallery.Z1 - Gallery.Z0 - 3;
    static final double CANS_X = 34.5;

    private static void cans(ServerLevel level) {
        TARGETS.removeIf(target -> {
            if (target.kind != Kind.CAN) return false;
            if (target.look != null) target.look.discard();
            return true;
        });
        for (int k = 0; k < 8; k++) add(level, new Target(Kind.CAN, CAN, 0.6, 0.75, new Vec3(CANS_X, F + 2.5, FROM + 1.5 + k * 2.3)), "target_can");
    }

    private static void cansAndDucks(ServerLevel level) {
        if (clock % 300 == 0) cans(level);
        // One gold duck, once, in the far row.
        if (clock == 20 * 28) {
            Target gold = add(level, new Target(Kind.GOLD, GOLD, 1.25, 1.0, new Vec3(ROW_X[2], ROW_Y[2] + 1.3, FROM)), "target_duck_gold");
            gold.row = 2;
            gold.along = 0;
            gold.left = (int) (SPAN / Math.abs(ROW_SPEED[2]));
        }
        for (Target target : List.copyOf(TARGETS)) {
            if (target.kind != Kind.DUCK && target.kind != Kind.GOLD) continue;
            double before = target.along;
            target.along = (target.along + Math.abs(ROW_SPEED[target.row])) % SPAN;
            // A duck that was shot is back when its place comes round.
            if (target.along < before && target.down && target.kind == Kind.DUCK) revive(level, target);
            double z = ROW_SPEED[target.row] > 0 ? FROM + target.along : FROM + SPAN - target.along;
            target.at = new Vec3(target.at.x, target.at.y, z);
        }
    }

    private static void revive(ServerLevel level, Target target) {
        target.down = false;
        TARGETS.remove(target);
        add(level, target, "target_duck");
    }

    // ---- Round 2: the painted street -----------------------------------------------------------------

    /** Twelve windows and four doors: {z, y}. */
    static final double[][] SLOTS = new double[16][];

    static {
        for (int i = 0; i < 12; i++) SLOTS[i] = new double[] {Gallery.Z0 + 3.5 + i % 6 * 3.4, F + (i < 6 ? 4.5 : 7.5)};
        for (int i = 0; i < 4; i++) SLOTS[12 + i] = new double[] {Gallery.Z0 + 5.2 + i * 4.55, F + 1.2};
    }

    static final double STREET_X = Gallery.X1 - 1.8;
    private static final int[] BUSY = new int[16];

    private static void theStreet(ServerLevel level) {
        for (int i = 0; i < BUSY.length; i++) if (BUSY[i] > 0) BUSY[i]--;
        if (clock % 14 == 1) {
            int slot = sheet.nextInt(SLOTS.length);
            double roll = sheet.nextDouble();
            if (BUSY[slot] == 0) {
                Vec3 at = new Vec3(STREET_X, SLOTS[slot][1], SLOTS[slot][0]);
                if (roll < 0.6) {
                    add(level, new Target(Kind.BANDIT, BANDIT, 1.2, 1.9, at), "target_bandit").left = 24;
                    BUSY[slot] = 30;
                } else if (roll < 0.8) {
                    add(level, new Target(Kind.TOWNSFOLK, TOWNSFOLK, 1.25, 1.8, at), "target_townsfolk").left = 24;
                    BUSY[slot] = 30;
                } else {
                    // One of the townsfolk, and a bandit behind who stays when they go: 80, if you wait.
                    add(level, new Target(Kind.TOWNSFOLK, TOWNSFOLK, 1.25, 1.8, at.add(-0.4, 0, 0)), "target_townsfolk").left = 24;
                    add(level, new Target(Kind.BANDIT, BANDIT_BEHIND, 1.2, 1.9, at), "target_bandit").left = 40;
                    BUSY[slot] = 46;
                }
            }
        }
        // A bottle, thrown across the hall.
        if (clock % 60 == 30) {
            Target bottle = add(level, new Target(Kind.BOTTLE, BOTTLE, 0.5, 0.8, new Vec3(40.5, F + 2, FROM)), "target_bottle");
            bottle.left = 32;
            bottle.row = sheet.nextBoolean() ? 1 : -1;
        }
        for (Target target : TARGETS) {
            if (target.kind != Kind.BOTTLE) continue;
            double t = ++target.age / 32.0, across = target.row > 0 ? t : 1 - t;
            target.at = new Vec3(target.at.x, F + 2 + 4 * 5.5 * t * (1 - t), FROM + SPAN * across);
        }
    }

    // ---- Round 3: the Barker --------------------------------------------------------------------------

    static final double BARKER_X = 40.5;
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
        // From 1,000 he rolls along his rail.
        if (best >= 1000) {
            barkerZ += barkerWay * 0.12;
            if (barkerZ > FROM + SPAN - 2 || barkerZ < FROM + 2) barkerWay = -barkerWay;
        }
        moveBarker();
        if (barker != null) barker.loop(best >= 1000 ? "move" : "idle");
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
        nextAttack = best >= 2000 ? 26 : best >= 1000 ? 30 : 34;
        // One target at a time, two from 1,000, and one more for each player after the first.
        int many = (best >= 1000 ? 2 : 1) + SHOOTERS.size() - 1;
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
                if (target.kind != Kind.DUCK) TARGETS.remove(target);
                continue;
            }
            if (target.kind == Kind.CAN && target.flying) target.at = target.at.add(0.05, 0.28 - ++target.age * 0.022, 0);
            if (target.wait > 0) target.wait--;
            if (target.left > 0 && --target.left == 0) {
                away(target);
                continue;
            }
            if (target.look != null) {
                Vec3 world = FrontierWalk.world(target.at.x, target.at.y, target.at.z);
                target.look.setPos(world);
            }
        }
    }

    /** The board over the far wall, as big as the wall: the mark, the time, and everybody's score in order. */
    private static void board(ServerLevel level) {
        if (!show) return;
        List<Component> lines = new ArrayList<>(lines());
        // The best anybody here has ever shot it, from their profile.
        List<ServerPlayer> here = SHOOTERS.keySet().stream().map(id -> level.getServer().getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).toList();
        Object[] ever = GameRecords.bestOf(here, GameRecords.round(round));
        if (ever != null) lines.add(Component.translatable("killclaude.frontier.record.ever", ever[0], ever[1]).withStyle(ChatFormatting.LIGHT_PURPLE));
        Boards.write(level, "few_shot", new Vec3(Gallery.X1 - 1.1, F + Gallery.HIGH - 3.2, 88.5), 90, 4f, lines);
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
        for (Target target : TARGETS) if (target.look != null) target.look.discard();
        TARGETS.clear();
        if (barker != null) barker.discard();
        barker = null;
        AIMED.clear();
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
