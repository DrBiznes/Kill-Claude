package com.killclaude.subagent.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The life at the ranch (docs/SUBAGENTS.md §6), in the player's own game only: up to four people stand on the same meadow, and
 * each has other Subagents. Twelve run around, the rest have a nap in the barn.
 */
public final class RanchLife {
    private RanchLife() {}

    private static final double SEEN_FROM = 72;
    private static final int AWAKE = 12;
    private static final double WALK = 0.11, RUN = 0.22;
    /** Whoever comes back sooner than this has been told everything. */
    private static final int AWAY = 20 * 45;

    private static @Nullable ClientLevel in;
    private static final Map<String, RanchPet> HOME = new LinkedHashMap<>();
    static final RanchToys TOYS = new RanchToys();
    private static @Nullable Vec3 lastWith;
    private static boolean here;
    private static int ticks, leftAt = -AWAY, talkAt, toyAt;

    static void init(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || in == null || in != Minecraft.getInstance().level) return;
            TOYS.render(event, in);
        });
    }

    /** Where the level's coordinates are in the world. */
    static Vec3 world(Vec3 at) {
        return HubLayout.LAND.world(at);
    }

    /** What is going on, for the robot, which asks from the server's thread. */
    public record Seen(int all, int naps, int playing, List<Vec3> awake) {}

    /** For robots: how often one was petted. */
    public static volatile int petted;

    public static volatile Seen seen = new Seen(0, 0, 0, List.of());

    /** For robots: what this client was told stands there. */
    public static int stands(Building building) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? -1 : RanchLook.level(level, building);
    }

    /** For robots: whether this client has that block there, in the world's coordinates. */
    public static boolean sees(Vec3 at, Block block) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getBlockState(BlockPos.containing(at)).is(block);
    }

    private static Seen look() {
        Predicate<RanchPet> naps = p -> p.doing == RanchPet.Doing.NAP, plays = p -> p.seated || p.doing == RanchPet.Doing.BALL;
        return new Seen(HOME.size(), (int) HOME.values().stream().filter(naps).count(), (int) HOME.values().stream().filter(plays).count(),
                HOME.values().stream().filter(naps.or(plays).negate()).map(Entity::position).toList());
    }

    private static void tick() {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        LocalPlayer player = game.player;
        if (game.isPaused() && level == in) return;
        ticks++;
        // Not while the land is still being put down.
        boolean near = level != null && player != null && HubLayout.of(level) == HubLayout.LAND && player.position().closerThan(world(HubRanch.MIDDLE), SEEN_FROM)
                && !level.isEmptyBlock(BlockPos.containing(world(HubRanch.MIDDLE)).below());
        if (!near || level != in) {
            HOME.values().forEach(Entity::discard);
            HOME.clear();
            TOYS.reset();
            lastWith = null;
            in = near ? level : null;
            if (here) leftAt = ticks;
            here = false;
            seen = look();
            if (!near) return;
        }
        RandomSource random = level.random;
        makeRoom(level);
        settle(level, player);
        TOYS.tick(level, player, HOME.values());
        greet(player, random);
        if (ticks % 10 == 0) play(random);
        for (RanchPet pet : HOME.values()) think(pet, player, random);
        chatter(player, random);
        seen = look();
    }

    // ---- Who is at home ----------------------------------------------------------------------------------

    private static void settle(ClientLevel level, LocalPlayer player) {
        for (SubagentEntity pet : level.getEntitiesOfClass(SubagentEntity.class, player.getBoundingBox().inflate(16), p -> !(p instanceof RanchPet) && p.owner() == player)) lastWith = pet.position();
        Herd herd = MyProfile.get(Herd.PART);
        boolean first = HOME.isEmpty();
        List<Herd.One> home = herd.all().stream().filter(one -> one.isA() != null && !one.key().equals(herd.with())).toList();
        Set<String> keys = new HashSet<>();
        int beds = HubRanch.BEDS.size();
        for (Herd.One one : home) {
            RanchPet pet = HOME.get(one.key());
            if (pet != null) pet.wear(one);
            keys.add(one.key());
        }
        HOME.values().removeIf(pet -> {
            if (keys.contains(pet.key()) && !pet.isRemoved()) return false;
            pet.puff();
            TOYS.leave(pet);
            pet.discard();
            return true;
        });
        // Whoever was found last is out on the meadow. The others take turns.
        List<Herd.One> order = new ArrayList<>(home.reversed());
        order.sort(Comparator.comparing(one -> !one.wrapped()));
        for (Herd.One one : order) {
            if (HOME.containsKey(one.key())) continue;
            boolean back = !first && lastWith != null && one.key().equals(before);
            long up = HOME.values().stream().filter(p -> p.doing != RanchPet.Doing.NAP).count(), naps = HOME.size() - up;
            if (up < AWAKE || back) {
                Vec3 at = back && free(lastWith) ? lastWith : first ? spot(level.random, null) : world(HubRanch.DOOR);
                add(level, new RanchPet(level, one, at), !first);
            } else if (naps < beds) {
                RanchPet pet = new RanchPet(level, one, world(HubRanch.BEDS.get(freeBed())).add(0, 0.07, 0));
                pet.setYRot(90);
                pet.nap();
                add(level, pet, false);
            }
        }
        if (!herd.with().isEmpty()) before = herd.with();
    }

    /** The one that came along last. */
    private static String before = "";

    private static int freeBed() {
        for (int i = 0; i < HubRanch.BEDS.size(); i++) {
            Vec3 bed = world(HubRanch.BEDS.get(i));
            if (HOME.values().stream().noneMatch(p -> p.doing == RanchPet.Doing.NAP && p.from(bed) < 0.5)) return i;
        }
        return 0;
    }

    private static void add(ClientLevel level, RanchPet pet, boolean puff) {
        HOME.put(pet.key(), pet);
        level.addEntity(pet);
        if (puff) pet.puff();
    }

    // ---- What they are up to ----------------------------------------------------------------------------

    /** Where nobody runs, with what the host has built. */
    private static List<AABB> taken = List.of();

    static List<AABB> taken() {
        return taken;
    }

    /** Something was built, maybe where somebody was standing. */
    private static void makeRoom(ClientLevel level) {
        List<AABB> now = RanchSites.taken(one -> RanchLook.level(level, one));
        if (now.equals(taken)) return;
        taken = now;
        for (RanchPet pet : HOME.values()) {
            if (pet.doing != RanchPet.Doing.ROAM && pet.doing != RanchPet.Doing.GREET || taken.stream().noneMatch(box -> box.move(world(Vec3.ZERO)).contains(pet.position().add(0, 0.5, 0)))) continue;
            pet.puff();
            pet.stop();
            pet.setPos(spot(level.random, null));
            pet.puff();
        }
    }

    private static boolean free(Vec3 world) {
        Vec3 at = world.subtract(world(Vec3.ZERO));
        return Math.hypot(at.x - HubRanch.MIDDLE.x, at.z - HubRanch.MIDDLE.z) < HubRanch.RUN && taken.stream().noneMatch(box -> box.contains(at.x, HubRanch.MIDDLE.y + 0.5, at.z));
    }

    /** Somewhere on the meadow, with nothing in between if somebody wants to walk there. */
    static Vec3 spot(RandomSource random, @Nullable Vec3 from) {
        Vec3 origin = world(Vec3.ZERO), at = world(HubRanch.MIDDLE);
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * HubRanch.RUN;
            at = world(HubRanch.MIDDLE).add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (!free(at)) continue;
            Vec3 b = at.subtract(origin).add(0, 0.5, 0), c = from == null ? b : from.subtract(origin).add(0, 0.5, 0);
            if (from == null || taken.stream().allMatch(box -> box.inflate(0.4, 2, 0.4).clip(c, b).isEmpty())) return at;
        }
        return at;
    }

    /** Where the player is, or as near as one gets if that is at the fence or in the gate. */
    private static Vec3 meet(LocalPlayer player) {
        Vec3 middle = world(HubRanch.MIDDLE), out = player.position().subtract(middle).multiply(1, 0, 1);
        double most = HubRanch.RUN - 0.3;
        return out.length() < most ? player.position() : middle.add(out.normalize().scale(most));
    }

    private static List<RanchPet> idle(Predicate<RanchPet> which) {
        return HOME.values().stream().filter(p -> p.doing == RanchPet.Doing.ROAM).filter(which).toList();
    }

    /** They come running when you do, and one of them reports. */
    private static void greet(LocalPlayer player, RandomSource random) {
        boolean now = player.position().closerThan(world(HubRanch.MIDDLE), HubRanch.REACH);
        if (now == here) return;
        here = now;
        if (!now) {
            leftAt = ticks;
            return;
        }
        if (ticks - leftAt < AWAY) return;
        for (RanchPet pet : idle(p -> true).stream().sorted(Comparator.comparingDouble(p -> p.distanceToSqr(player))).limit(5).toList()) {
            pet.doing = RanchPet.Doing.GREET;
            pet.rest = 160 + random.nextInt(60);
        }
    }

    private static void play(RandomSource random) {
        if (ticks < toyAt || idle(p -> true).size() < 3) return;
        toyAt = ticks + 40 + random.nextInt(80);
        List<RanchPet> free = new ArrayList<>(idle(p -> !p.isRemoved()));
        java.util.Collections.shuffle(free, new java.util.Random(random.nextLong()));
        TOYS.invite(free, HOME.size());
    }

    private static void think(RanchPet pet, LocalPlayer player, RandomSource random) {
        if (pet.isRemoved()) return;
        if (pet.stuck()) {
            pet.stop();
            if (pet.doing != RanchPet.Doing.ROAM) TOYS.leave(pet);
            pet.go(spot(random, pet.position()), WALK);
        }
        switch (pet.doing) {
            case ROAM -> {
                if (pet.going()) return;
                if (--pet.rest > 0) {
                    if (pet.distanceTo(player) < 5) pet.turn(player.position(), 12);
                    return;
                }
                pet.rest = 30 + random.nextInt(120);
                if (random.nextInt(4) == 0) pet.hop(0.32);
                else pet.go(spot(random, pet.position()), random.nextInt(3) == 0 ? RUN : WALK);
            }
            case GREET -> {
                double far = pet.distanceTo(player);
                Vec3 to = meet(player);
                if (far > 2.6 && here && pet.from(to) > 0.5 && free(to)) pet.go(to, RUN);
                else {
                    pet.stop();
                    pet.turn(player.position(), 20);
                    if (far < 5 && ticks > talkAt) {
                        speak(pet, event(pet, "report"), random);
                        pet.showOff();
                    }
                    else if (pet.onGround() && random.nextInt(30) == 0) pet.hop(0.3);
                }
                if (--pet.rest <= 0) {
                    pet.doing = RanchPet.Doing.ROAM;
                    pet.rest = random.nextInt(60);
                }
            }
            case NAP, BALL, SEESAW, BARREL -> {}
        }
    }

    /** Now and then somebody near you has something to add. */
    private static void chatter(LocalPlayer player, RandomSource random) {
        if (!here || ticks < talkAt || random.nextInt(100) != 0) return;
        List<RanchPet> near = HOME.values().stream().filter(p -> p.distanceTo(player) < 7).toList();
        if (near.isEmpty()) return;
        RanchPet pet = near.get(random.nextInt(near.size()));
        speak(pet, event(pet, pet.doing == RanchPet.Doing.NAP ? "nap" : pet.seated ? "toy" : "chat"), random);
    }

    /** What is new about it comes before anything else it could say. */
    private static String event(RanchPet pet, String otherwise) {
        return pet.wrapped() ? "bundle" : otherwise;
    }

    private static void speak(RanchPet pet, String event, RandomSource random) {
        String base = "killclaude.ranch." + event + ".";
        int n = 0;
        while (Language.getInstance().has(base + (n + 1))) n++;
        if (n == 0) return;
        pet.say(Component.translatable(base + (1 + random.nextInt(n))));
        // One at a time.
        talkAt = ticks + 260 + random.nextInt(200);
        pet.level().playLocalSound(pet.getX(), pet.getY(), pet.getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.NEUTRAL, 0.5f, 1.4f, false);
    }
}
